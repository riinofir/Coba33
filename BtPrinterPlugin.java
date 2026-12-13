package id.billingwifi.app;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.os.Build;
import android.util.Base64;
import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;
import java.io.OutputStream;
import java.util.UUID;

@CapacitorPlugin(
    name = "BtPrinter",
    permissions = { @Permission(alias = "bt", strings = { Manifest.permission.BLUETOOTH_CONNECT }) }
)
public class BtPrinterPlugin extends Plugin {
    private static final UUID SPP = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private BluetoothSocket socket;

    private boolean needPerm() {
        return Build.VERSION.SDK_INT >= 31 && getPermissionState("bt") != PermissionState.GRANTED;
    }

    @PluginMethod
    public void list(PluginCall call) {
        if (needPerm()) {
            requestPermissionForAlias("bt", call, "permCb");
            return;
        }
        doList(call);
    }

    @PluginMethod
    public void connect(PluginCall call) {
        if (needPerm()) {
            requestPermissionForAlias("bt", call, "permCb");
            return;
        }
        doConnect(call);
    }

    @PermissionCallback
    private void permCb(PluginCall call) {
        if (needPerm()) {
            call.reject("Izin Bluetooth ditolak");
            return;
        }
        if ("list".equals(call.getMethodName())) doList(call);
        else doConnect(call);
    }

    private void doList(PluginCall call) {
        try {
            BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
            if (ad == null) { call.reject("Perangkat tidak mendukung Bluetooth"); return; }
            if (!ad.isEnabled()) { call.reject("Aktifkan Bluetooth dulu"); return; }
            JSArray arr = new JSArray();
            for (BluetoothDevice d : ad.getBondedDevices()) {
                JSObject o = new JSObject();
                o.put("name", d.getName() == null ? d.getAddress() : d.getName());
                o.put("address", d.getAddress());
                arr.put(o);
            }
            JSObject r = new JSObject();
            r.put("devices", arr);
            call.resolve(r);
        } catch (Exception e) {
            call.reject("Gagal membaca daftar printer");
        }
    }

    private void doConnect(final PluginCall call) {
        final String addr = call.getString("address");
        new Thread(() -> {
            try {
                BluetoothAdapter ad = BluetoothAdapter.getDefaultAdapter();
                if (ad == null || !ad.isEnabled()) { call.reject("Aktifkan Bluetooth dulu"); return; }
                closeQuiet();
                BluetoothDevice dev = ad.getRemoteDevice(addr);
                ad.cancelDiscovery();
                try {
                    socket = dev.createRfcommSocketToServiceRecord(SPP);
                    socket.connect();
                } catch (Exception e1) {
                    closeQuiet();
                    socket = (BluetoothSocket) dev.getClass()
                        .getMethod("createRfcommSocket", int.class).invoke(dev, 1);
                    socket.connect();
                }
                call.resolve();
            } catch (Exception e) {
                closeQuiet();
                call.reject("Gagal terhubung");
            }
        }).start();
    }

    @PluginMethod
    public void write(final PluginCall call) {
        final String data = call.getString("data");
        new Thread(() -> {
            try {
                if (socket == null) { call.reject("Belum terhubung"); return; }
                byte[] b = Base64.decode(data, Base64.DEFAULT);
                OutputStream os = socket.getOutputStream();
                os.write(b);
                os.flush();
                call.resolve();
            } catch (Exception e) {
                closeQuiet();
                call.reject("Gagal mengirim data");
            }
        }).start();
    }

    @PluginMethod
    public void disconnect(PluginCall call) {
        closeQuiet();
        call.resolve();
    }

    private void closeQuiet() {
        try { if (socket != null) socket.close(); } catch (Exception ignored) {}
        socket = null;
    }
}
