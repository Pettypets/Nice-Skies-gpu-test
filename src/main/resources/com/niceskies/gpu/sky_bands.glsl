// Which color the sky has in a row of the screen. Used by our own shader and by the GPU plugin's, for its fog
uniform vec3 nsBands[12]; // from overhead down, and the horizon last
uniform vec3 nsView;      // bottom and height of the game view on the screen, and its height in rows
uniform vec2 nsLines;     // the row the lowest band ends at, and how many rows the bands cover

vec3 nsSky(float screenY) {
  float row = floor((1.0 - (screenY - nsView.x) / nsView.y) * nsView.z);
  float fade = row - nsLines.x + 5.0; // the last four rows fade into the horizon
  if (fade >= 5.0) {
    return nsBands[11];
  }
  if (fade >= 1.0) {
    return mix(nsBands[10], nsBands[11], fade / 5.0);
  }
  int band = 0;
  float bandRow = -1.0;
  for (int i = 1; i < 11; i++) {
    float start = nsLines.x - nsLines.y + floor(float(i) * nsLines.y / 11.0 + 0.5);
    if (row >= start) {
      band = i;
      bandRow = start;
    }
  }
  // One softer row between two bands
  return band > 0 && row == bandRow ? mix(nsBands[band - 1], nsBands[band], 0.5) : nsBands[band];
}
