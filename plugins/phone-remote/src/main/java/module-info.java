module com.duhonha.dynamusic.phoneremote {
    requires com.duhonha.dynamusic;
    requires jdk.httpserver;
    provides com.duhonha.dynamusic.plugin.api.DynaPlugin with com.duhonha.dynamusic.phoneremote.PhoneRemotePlugin;
}
