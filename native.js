import { BleClient } from '@capacitor-community/bluetooth-le';
import { Share } from '@capacitor/share';
import { Filesystem } from '@capacitor/filesystem';
import { registerPlugin } from '@capacitor/core';
const BtPrinter = registerPlugin('BtPrinter');
window.NATIVE = { BleClient, Share, Filesystem, BtPrinter };
