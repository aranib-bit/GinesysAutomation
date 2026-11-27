(function () {
  var KEY = 'gslSidebarHidden';
  function stored() { try { return localStorage.getItem(KEY) === '1'; } catch (e) { return false; } }
  function save(v) { try { localStorage.setItem(KEY, v ? '1' : '0'); } catch (e) { /* storage unavailable */ } }
  function apply(button, hidden) {
    document.body.classList.toggle('gsl-sidebar-hidden', hidden);
    button.textContent = hidden ? 'Show side bar' : 'Hide side bar';
  }
  function init() {
    if (document.getElementById('gsl-sidebar-toggle')) return;
    var button = document.createElement('button');
    button.id = 'gsl-sidebar-toggle';
    button.type = 'button';
    button.addEventListener('click', function () {
      var hidden = !document.body.classList.contains('gsl-sidebar-hidden');
      save(hidden);
      apply(button, hidden);
    });
    // Placement standard: top-left of the test-detail pane (inside .test-content, outside the
    // dynamically rendered .detail-body). Header is only a fallback for reports without a test view.
    var pane = document.querySelector('.test-view .test-content');
    if (pane) {
      var bar = document.createElement('div');
      bar.id = 'gsl-sidebar-bar';
      bar.appendChild(button);
      pane.insertBefore(bar, pane.firstChild);
    } else {
      (document.querySelector('.vheader') || document.body).appendChild(button);
    }
    apply(button, stored());
    // Auto-hide: clicking a test case in the left "Tests" list hides the side bar so the wide
    // report tables get the full width. Same state/persistence as the button; "Show side bar"
    // brings the list back to pick another test. Delegated, so it also covers list items that
    // Extent renders or filters after load.
    document.addEventListener('click', function (e) {
      var t = e.target;
      if (!t || !t.closest || !t.closest('.test-list .test-item')) return;
      if (document.body.classList.contains('gsl-sidebar-hidden')) return;
      save(true);
      apply(button, true);
    });
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init); else init();
})();
