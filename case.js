'use strict';

(() => {
  const view = document.querySelector('.assembly');
  const controls = document.querySelector('.scrub');
  const slider = controls.querySelector('input');
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)');
  let manual = false;
  let previous;
  let frame = 0;

  function separate(percent) {
    if (previous === percent) return;
    previous = percent;
    const fraction = percent / 100;
    view.style.setProperty('--open', fraction);
    slider.value = Math.round(percent);
    slider.setAttribute('aria-valuetext', percent === 0 ? 'Assembled' :
      percent === 100 ? 'Exploded' : Math.round(percent) + '% open');
  }

  // Finish before the footer even on tall screens with little scroll left.
  function followScroll() {
    frame = 0;
    const rect = view.getBoundingClientRect();
    const height = window.innerHeight;
    if (rect.top >= height) manual = false;
    view.classList.toggle('follow', !manual && rect.top < height && !reduced.matches);
    if (manual) return;
    if (reduced.matches) return separate(100);
    const center = rect.top + rect.height / 2;
    const bottom = document.documentElement.scrollHeight - window.scrollY - height;
    const start = height * 0.83;
    const finish = Math.max(height * 0.43, center - bottom + 28);
    const t = Math.min(1, Math.max(0, (start - center) / Math.max(1, start - finish)));
    separate(100 * t * t * (3 - 2 * t));
  }

  function schedule() {
    if (!frame) frame = requestAnimationFrame(followScroll);
  }
  slider.addEventListener('input', () => {
    manual = true;
    view.classList.remove('follow');
    separate(slider.valueAsNumber);
  });
  reduced.addEventListener('change', () => { manual = false; schedule(); });
  window.addEventListener('scroll', schedule, { passive: true });
  window.addEventListener('resize', schedule);
  window.addEventListener('pageshow', schedule);
  controls.hidden = false;
  followScroll();
})();
