// From the fog's flat color to the sky behind it. Only while the fog has our horizon's color, so not when the sky is
// hidden or another plugin picked the color
vec3 nsFogToSky(vec3 nsFog) {
  return nsView.y > 0.0 && distance(nsFog, nsBands[11]) < 0.003 ? nsSky(gl_FragCoord.y) - nsFog : vec3(0.0);
}
