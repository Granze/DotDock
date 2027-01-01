'use strict';

const $ = selector => document.querySelector(selector);
const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');
const video = $('video');
const play = $('.play');

function videoState() {
  const running = !video.paused && !video.ended;
  play.classList.toggle('running', running);
  play.setAttribute('aria-label', running ? 'Pause demo' : 'Play demo');
}
function startVideo() {
  video.play().catch(videoState);
}
if (video.canPlayType('video/mp4')) {
  video.controls = false;
  video.muted = true;
  play.hidden = false;
  video.addEventListener('play', videoState);
  video.addEventListener('pause', videoState);
  play.addEventListener('click', () => video.paused ? startVideo() : video.pause());
  video.addEventListener('error', () => {
    play.hidden = true;
    video.controls = true;
  });
  if (!reducedMotion.matches) startVideo();
}
reducedMotion.addEventListener('change', e => { if (e.matches) video.pause(); });

const face = $('.face');
const screenBox = $('.screen');
const digits = $('#numbers');
const flips = $('.flips');
const fuzzy = $('.fuzzy');
const dateField = $('.date');
const level = $('.level');
const showDate = $('#show-date');
const showBattery = $('#show-battery');
const styles = document.querySelectorAll('input[name="style"]');
const hours = ['twelve','one','two','three','four','five','six','seven','eight','nine','ten','eleven'];
const minutes = ['', 'five', 'ten', 'a quarter', 'twenty', 'twenty-five', 'half'];
const pad = n => String(n).padStart(2, '0');
const time = d => pad(d.getHours()) + ':' + pad(d.getMinutes());
const dateOptions = { weekday: 'long', month: 'long', day: 'numeric' };
let style = $('input[name="style"]:checked').value;
let lastTime = '';
let timer;

// Keep the same five-minute rounding and noon / midnight rules as ClockLayout.java.
function phrase(h, m) {
  const step = Math.floor((m + 2) / 5);
  const target = (h + (step > 6 ? 1 : 0)) % 24;
  const name = hours[target % 12];
  if (step === 0 || step === 12)
    return ['It’s', target === 0 ? 'midnight' : target === 12 ? 'noon' : name + ' o’clock'];
  return ['It’s ' + minutes[step > 6 ? 12 - step : step] + (step > 6 ? ' to' : ' past'), name];
}

function fitWords() {
  if (fuzzy.hidden || !fuzzy.clientWidth) return;
  for (const line of fuzzy.children) {
    line.style.fontSize = '';
    const size = parseFloat(getComputedStyle(line).fontSize);
    if (line.scrollWidth > fuzzy.clientWidth)
      line.style.fontSize = (size * (fuzzy.clientWidth - 3) / line.scrollWidth) + 'px';
  }
}

function simple(value) {
  const bold = style === 'bold';
  digits.classList.toggle('bold', bold);
  const cells = bold ? [116,333,500,667,884] : [112,332,500,668,888];
  digits.replaceChildren(...Array.from(value, (character, index) => {
    const cell = document.createElementNS('http://www.w3.org/2000/svg', 'text');
    cell.setAttribute('x', cells[index]);
    cell.setAttribute('y', character === ':' ? 272 : 308);
    cell.textContent = character;
    return cell;
  }));
}

function leaf(value, classes) {
  const part = document.createElement('span');
  part.className = 'leaf ' + classes;
  const number = document.createElement('b');
  number.textContent = value;
  part.append(number);
  return part;
}
function flipClock(value, previous) {
  flips.replaceChildren(...Array.from(value, (character, index) => {
    const flap = document.createElement('span');
    flap.className = index === 2 ? 'sep' : 'flap';
    if (index === 2) return flap;
    const move = !reducedMotion.matches && previous && character !== previous[index];
    const top = leaf(character, 'top');
    const bottom = leaf(character, 'bottom');
    flap.append(top, bottom);
    if (move) {
      const old = leaf(previous[index], 'bottom');
      const folding = leaf(previous[index], 'top before');
      const reveal = leaf(character, 'bottom after');
      flap.append(old, folding, reveal);
      const finish = () => { old.remove(); folding.remove(); reveal.remove(); };
      reveal.addEventListener('animationend', finish, { once: true });
      window.setTimeout(finish, 730);
    }
    return flap;
  }));
}

function details() {
  dateField.hidden = !showDate.checked;
  level.hidden = !showBattery.checked;
  screenBox.classList.toggle('bare', dateField.hidden && level.hidden);
  fitWords();
}

function refresh(preview = false) {
  window.clearTimeout(timer);
  const now = new Date();
  const current = time(now);
  dateField.textContent = now.toLocaleDateString('en-GB', dateOptions);
  dateField.dateTime = [now.getFullYear(),pad(now.getMonth()+1),pad(now.getDate())].join('-');
  face.dateTime = current;
  face.setAttribute('aria-label', 'Local time ' + current);
  const wordsOrTiles = style === 'flip' || style === 'fuzzy';
  digits.toggleAttribute('hidden', wordsOrTiles);
  flips.hidden = style !== 'flip';
  fuzzy.hidden = style !== 'fuzzy';
  if (style === 'flip') {
    flipClock(current, preview ? time(new Date(now.getTime() - 60000)) : lastTime);
  } else if (style === 'fuzzy') {
    const lines = phrase(now.getHours(), now.getMinutes());
    lines.forEach((value,i) => { fuzzy.children[i].textContent = value; });
    face.setAttribute('aria-label', lines.join(' '));
    fitWords();
  } else {
    simple(current);
  }
  lastTime = current;
  timer = window.setTimeout(refresh, 60050 - (now.getSeconds() * 1000 + now.getMilliseconds()));
}

styles.forEach(input => input.addEventListener('change', () => {
  style = input.value;
  refresh(true);
}));
showDate.addEventListener('change', details);
showBattery.addEventListener('change', details);
document.addEventListener('visibilitychange', () => { if (!document.hidden) refresh(); });
window.addEventListener('pageshow', () => { details(); refresh(); });
if ('ResizeObserver' in window) new ResizeObserver(fitWords).observe(screenBox);
document.fonts.ready.then(fitWords);
details();
refresh();
