// ════════════════════════════════════════════════════════════
// TalentTrack — Modern Client-side JavaScript
// Professional Talent Management Dashboard
// ════════════════════════════════════════════════════════════

document.addEventListener('DOMContentLoaded', function () {
    // Initialize: Highlight active sidebar link based on current path
    initializeSidebarActive();
    
    // Initialize: Setup any tooltips or interactive elements
    initializeTooltips();
});

/**
 * Highlights the active sidebar navigation item based on current URL
 */
function initializeSidebarActive() {
    const currentPath = window.location.pathname;
    
    document.querySelectorAll('.sidebar-nav-item').forEach(function (link) {
        const href = link.getAttribute('href');
        
        if (href && currentPath.startsWith(href) && href !== '/') {
            link.classList.add('active');
        } else if (href === '/' + currentPath.split('/')[1]) {
            link.classList.add('active');
        } else {
            link.classList.remove('active');
        }
    });
}

/**
 * Initialize Bootstrap tooltips if available
 */
function initializeTooltips() {
    // Check if Bootstrap is available
    if (typeof bootstrap !== 'undefined') {
        const tooltipTriggerList = [].slice.call(document.querySelectorAll('[data-bs-toggle="tooltip"]'));
        tooltipTriggerList.map(function (tooltipTriggerEl) {
            return new bootstrap.Tooltip(tooltipTriggerEl);
        });
    }
}
