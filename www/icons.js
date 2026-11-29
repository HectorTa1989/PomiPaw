const paths = {
  house: '<path d="m3 11 9-8 9 8M5 10v10h5v-6h4v6h5V10"/>',
  cup: '<path d="M3 8h13v5a6.5 6.5 0 0 1-13 0zM16 9h2a3 3 0 0 1 0 6h-2M3 21h16M6 5c-2-2 2-2 0-4m5 4c-2-2 2-2 0-4"/>',
  book: '<path d="M12 5c-3-2-7-2-10-1v15c3-1 7-1 10 1 3-2 7-2 10-1V4c-3-1-7-1-10 1Zm0 0v15"/>',
  music:
    '<path d="M9 18V5l11-2v13M9 8l11-2"/><ellipse cx="6" cy="18" rx="3" ry="2.5"/><ellipse cx="17" cy="16" rx="3" ry="2.5"/>',
  chevron: '<path d="m6 9 6 6 6-6"/>',
  leaf: '<path d="M3 20C4 8 10 4 21 3c-1 12-5 17-14 15M3 21l12-12"/>',
  sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2v2m0 16v2M2 12h2m16 0h2M5 5l2 2m10 10 2 2M5 19l2-2M17 7l2-2"/>',
  expand: '<path d="M3 9V3h6m6 0h6v6m0 6v6h-6m-6 0H3v-6"/>',
  paw: '<ellipse cx="5" cy="10" rx="2" ry="3"/><ellipse cx="10" cy="6" rx="2" ry="3"/><ellipse cx="16" cy="6" rx="2" ry="3"/><ellipse cx="20" cy="11" rx="2" ry="3"/><path d="M6.5 18c0-2 3-6 5.5-6s6 4 6 6c0 4-4 2-6 2s-5.5 2-5.5-2Z"/>',
  timer:
    '<circle cx="12" cy="14" r="8"/><path d="M10 2h4m-2 0v4m0 5v4l3 1m3-10 2 2"/>',
  sliders:
    '<path d="M3 6h7m4 0h7M3 17h11m4 0h3"/><circle cx="12" cy="6" r="2"/><circle cx="16" cy="17" r="2"/>',
  play: '<path fill="currentColor" stroke="none" d="M6 3.8c0-.8.8-1.2 1.5-.8l13 8a1.1 1.1 0 0 1 0 2l-13 8c-.7.4-1.5 0-1.5-.8Z"/>',
  pause: '<path d="M8 4v16M16 4v16" stroke-width="4"/>',
  arrow: '<path d="M4 12h15m-6-6 6 6-6 6"/>',
  close: '<path d="m5 5 14 14M5 19 19 5"/>',
  check: '<path d="m4 12 5 5L20 6"/>',
  clock: '<circle cx="12" cy="12" r="9"/><path d="M12 6v6l4 2"/>',
  moon: '<path d="M21 15A9 9 0 0 1 9 3a9 9 0 1 0 12 12Z"/>',
  flower:
    '<path d="M12 9c-6-11-13 1-5 4-5 8 6 12 7 4 8 6 13-6 4-7 1-8-7-9-6-1Z"/><circle cx="12" cy="12" r="2"/>',
};
function icon(name) {
  return (
    '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.65" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">' +
    (paths[name] || "") +
    "</svg>"
  );
}
function icons(root = document) {
  root
    .querySelectorAll("[data-icon]")
    .forEach((e) => (e.innerHTML = icon(e.dataset.icon)));
}
