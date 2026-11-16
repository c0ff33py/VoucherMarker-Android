/* Offline HTML-to-canvas renderer for Voucher Maker.
 * Uses SVG foreignObject, so no CDN/network dependency is required.
 */
(function (global) {
  'use strict';

  function copyComputedStyles(source, target) {
    if (source.nodeType !== 1 || target.nodeType !== 1) return;
    const computed = global.getComputedStyle(source);
    let css = '';
    for (let i = 0; i < computed.length; i++) {
      const name = computed[i];
      css += name + ':' + computed.getPropertyValue(name) + ';';
    }
    target.setAttribute('style', css);

    if (source instanceof HTMLInputElement) {
      target.setAttribute('value', source.value || '');
      if (source.type === 'checkbox' || source.type === 'radio') {
        if (source.checked) target.setAttribute('checked', 'checked');
        else target.removeAttribute('checked');
      }
    } else if (source instanceof HTMLTextAreaElement) {
      target.textContent = source.value;
    } else if (source instanceof HTMLSelectElement) {
      target.value = source.value;
      Array.from(target.options || []).forEach((option, index) => {
        if (source.options[index] && source.options[index].selected) option.setAttribute('selected', 'selected');
        else option.removeAttribute('selected');
      });
    }

    if (source instanceof HTMLImageElement) {
      // Set CORS mode before src so the browser applies it to the image request.
      target.setAttribute('crossorigin', 'anonymous');
      target.setAttribute('src', source.currentSrc || source.src);
    }
  }

  function cloneWithStyles(source, filter) {
    if (source.nodeType === Node.ELEMENT_NODE && filter && !filter(source)) return null;
    if (source.nodeType === Node.TEXT_NODE) return document.createTextNode(source.nodeValue || '');
    if (source.nodeType !== Node.ELEMENT_NODE) return null;

    if (source instanceof HTMLCanvasElement) {
      const image = document.createElement('img');
      try { image.src = source.toDataURL('image/png'); } catch (_) { image.src = ''; }
      copyComputedStyles(source, image);
      return image;
    }

    const target = source.cloneNode(false);
    copyComputedStyles(source, target);
    for (const child of Array.from(source.childNodes)) {
      const clonedChild = cloneWithStyles(child, filter);
      if (clonedChild) target.appendChild(clonedChild);
    }
    return target;
  }

  async function toCanvas(node, options) {
    options = options || {};
    if (!node) throw new Error('Capture element မတွေ့ပါ');
    if (document.fonts && document.fonts.ready) await document.fonts.ready;

    const rect = node.getBoundingClientRect();
    const width = Math.max(1, Math.ceil(options.width || node.scrollWidth || rect.width));
    const height = Math.max(1, Math.ceil(options.height || node.scrollHeight || rect.height));
    const outWidth = Math.max(1, Math.ceil(options.canvasWidth || width * (options.pixelRatio || 1)));
    const outHeight = Math.max(1, Math.ceil(options.canvasHeight || height * (options.pixelRatio || 1)));

    const clone = cloneWithStyles(node, options.filter);
    if (!clone) throw new Error('Capture element ကို clone မလုပ်နိုင်ပါ');
    clone.setAttribute('xmlns', 'http://www.w3.org/1999/xhtml');
    clone.style.setProperty('width', width + 'px', 'important');
    clone.style.setProperty('min-width', width + 'px', 'important');
    clone.style.setProperty('max-width', 'none', 'important');
    clone.style.setProperty('height', height + 'px', 'important');
    clone.style.setProperty('margin', '0', 'important');
    clone.style.setProperty('overflow', 'visible', 'important');

    const markup = new XMLSerializer().serializeToString(clone);
    const svg = '<svg xmlns="http://www.w3.org/2000/svg" xmlns:xhtml="http://www.w3.org/1999/xhtml" width="' + width + '" height="' + height + '" viewBox="0 0 ' + width + ' ' + height + '"><foreignObject x="0" y="0" width="100%" height="100%">' + markup + '</foreignObject></svg>';
    const blob = new Blob([svg], { type: 'image/svg+xml;charset=utf-8' });
    const objectUrl = URL.createObjectURL(blob);

    try {
      const image = new Image();
      image.decoding = 'sync';
      await new Promise((resolve, reject) => {
        image.onload = resolve;
        image.onerror = () => reject(new Error('Voucher ပုံကို render မလုပ်နိုင်ပါ'));
        image.src = objectUrl;
      });
      const canvas = document.createElement('canvas');
      canvas.width = outWidth;
      canvas.height = outHeight;
      const context = canvas.getContext('2d');
      if (!context) throw new Error('Canvas မရနိုင်ပါ');
      if (options.backgroundColor) {
        context.fillStyle = options.backgroundColor;
        context.fillRect(0, 0, outWidth, outHeight);
      }
      context.drawImage(image, 0, 0, outWidth, outHeight);
      return canvas;
    } finally {
      URL.revokeObjectURL(objectUrl);
    }
  }

  global.htmlToImage = { toCanvas: toCanvas };
})(window);
