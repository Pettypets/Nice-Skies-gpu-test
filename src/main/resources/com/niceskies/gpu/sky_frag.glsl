out vec4 FragColor;

void main() {
  FragColor = vec4(nsSky(gl_FragCoord.y), 1);
}
