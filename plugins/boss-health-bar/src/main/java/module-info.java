module com.duhonha.dynamusic.bossbar {
    requires com.duhonha.dynamusic;

    provides com.duhonha.dynamusic.plugin.api.DynaPlugin with com.duhonha.dynamusic.bossbar.BossHealthBarPlugin;
}
