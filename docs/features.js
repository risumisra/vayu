(function () {
  var navToggle = document.getElementById("nav-toggle");
  var mobileMenu = document.getElementById("mobile-menu");
  var searchInput = document.getElementById("feature-search");
  var pills = document.querySelectorAll(".pill-btn[data-cat]");
  var cards = document.querySelectorAll(".g-card[data-cat]");
  var resultCount = document.getElementById("result-count");
  var emptyState = document.getElementById("empty-state");
  var activeCat = "all";

  if (navToggle && mobileMenu) {
    navToggle.addEventListener("click", function () {
      var open = mobileMenu.classList.toggle("is-open");
      navToggle.setAttribute("aria-expanded", open ? "true" : "false");
    });
  }

  function applyFilters() {
    var query = (searchInput ? searchInput.value : "").trim().toLowerCase();
    var shown = 0;
    for (var i = 0; i < cards.length; i++) {
      var card = cards[i];
      var cat = card.getAttribute("data-cat");
      var catMatch = activeCat === "all" || cat === activeCat;
      var textMatch = !query || card.textContent.toLowerCase().indexOf(query) !== -1;
      var visible = catMatch && textMatch;
      card.hidden = !visible;
      if (visible) {
        shown++;
      }
    }
    if (resultCount) {
      resultCount.textContent = "Showing " + shown + " of " + cards.length + " features";
    }
    if (emptyState) {
      emptyState.classList.toggle("is-visible", shown === 0);
    }
  }

  for (var p = 0; p < pills.length; p++) {
    pills[p].addEventListener("click", function () {
      activeCat = this.getAttribute("data-cat") || "all";
      for (var k = 0; k < pills.length; k++) {
        var on = pills[k] === this;
        pills[k].classList.toggle("is-active", on);
        pills[k].setAttribute("aria-selected", on ? "true" : "false");
      }
      applyFilters();
    });
  }

  if (searchInput) {
    searchInput.addEventListener("input", applyFilters);
  }

  for (var c = 0; c < cards.length; c++) {
    (function (card) {
      var btn = card.querySelector(".g-summary");
      if (!btn) {
        return;
      }
      btn.addEventListener("click", function () {
        var open = card.classList.toggle("is-open");
        btn.setAttribute("aria-expanded", open ? "true" : "false");
      });
    })(cards[c]);
  }
})();
