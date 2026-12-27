if (fFogAmount > 0.0) {
  FragColor.rgb += nsFogToSky(fogColor.rgb) * fFogAmount;
}
