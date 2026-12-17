module com.duhonha.dynamusic.beatpulse {
    requires com.duhonha.dynamusic;
    provides com.duhonha.dynamusic.plugin.api.DynaPlugin with com.duhonha.dynamusic.beatpulse.BeatPulsePlugin;
}
