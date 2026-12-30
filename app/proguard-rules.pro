# Keep BluetoothA2dp reflection helper methods intact if minification is enabled
-keepclassmembers class android.bluetooth.BluetoothA2dp {
    public boolean connect(android.bluetooth.BluetoothDevice);
    public boolean disconnect(android.bluetooth.BluetoothDevice);
}
