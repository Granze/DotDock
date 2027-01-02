'use strict';

(() => {
  const dialog = document.getElementById('rim-view');
  const inspect = document.querySelector('.inspect');
  if (dialog?.showModal && inspect) {
    inspect.hidden = false;
    inspect.addEventListener('click', () => {
      const image = dialog.querySelector('img');
      if (!image.hasAttribute('src')) image.src = image.dataset.src;
      dialog.showModal();
    });
    dialog.addEventListener('click', e => {
      if (e.target === dialog) dialog.close();
    });
  }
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
    if (reduced.matches) {
      view.classList.remove('follow');
      if (!manual) separate(100);
      return;
    }
    const rect = view.getBoundingClientRect();
    const height = window.innerHeight;
    const bottom = document.documentElement.scrollHeight - window.scrollY - height;
    if (rect.top >= height) manual = false;
    view.classList.toggle('follow', !manual && rect.top < height);
    if (manual) return;
    const center = rect.top + rect.height / 2;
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
  controls.hidden = false;
  separate(reduced.matches ? 100 : 0);

  // Avoid measuring the whole page during startup or tracking offscreen scrolls.
  function track(visible) {
    if (visible) {
      window.addEventListener('scroll', schedule, { passive: true });
      window.addEventListener('resize', schedule);
      schedule();
    } else {
      window.removeEventListener('scroll', schedule);
      window.removeEventListener('resize', schedule);
      cancelAnimationFrame(frame);
      frame = 0;
      manual = false;
      view.classList.remove('follow');
      separate(reduced.matches ? 100 : 0);
    }
  }
  if ('IntersectionObserver' in window) {
    new IntersectionObserver(([entry]) => track(entry.isIntersecting), {
      rootMargin: '120px 0px'
    }).observe(view);
  } else track(true);
})();
