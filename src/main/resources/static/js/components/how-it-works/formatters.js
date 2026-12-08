window.RRComponents = window.RRComponents || {};

window.RRComponents.Formatters = (() => {
  const inrWholeFormatter = new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 0,
    maximumFractionDigits: 0
  });

  function formatINRWhole(value) {
    const num = Math.round(Number(value) || 0);
    return inrWholeFormatter.format(num);
  }

  function clamp01(value) {
    return Math.max(0, Math.min(1, value));
  }

  function easeOutCubic(t) {
    const x = clamp01(t);
    return 1 - Math.pow(1 - x, 3);
  }

  return {
    formatINRWhole,
    clamp01,
    easeOutCubic
  };
})();
