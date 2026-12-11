document.querySelectorAll("[data-password-toggle]").forEach((button) => {
	button.addEventListener("click", () => {
		const input = document.getElementById(button.dataset.passwordToggle);
		if (!(input instanceof HTMLInputElement)) {
			return;
		}

		const showingPassword = input.type === "password";
		input.type = showingPassword ? "text" : "password";
		button.textContent = showingPassword ? "Ẩn" : "Hiện";
		button.setAttribute("aria-label", showingPassword ? "Ẩn mật khẩu" : "Hiện mật khẩu");
	});
});

const appShell = document.querySelector(".application-shell");
const sidebarToggle = document.querySelector("[data-sidebar-toggle]");
const sidebarBackdrop = document.querySelector("[data-sidebar-backdrop]");

if (appShell instanceof HTMLElement && sidebarToggle instanceof HTMLButtonElement) {
	const sidebarLinks = appShell.querySelectorAll(".sidebar-link");
	let activeLink = null;

	sidebarLinks.forEach((link) => {
		if (!(link instanceof HTMLAnchorElement)) {
			return;
		}
		const targetPath = link.dataset.appLink;
		const isMatch = targetPath === window.location.pathname
			|| (targetPath !== "/" && window.location.pathname.startsWith(`${targetPath}/`));
		if (isMatch && (!activeLink || targetPath.length > activeLink.dataset.appLink.length)) {
			activeLink = link;
		}
	});

	if (activeLink instanceof HTMLAnchorElement) {
		activeLink.classList.add("is-active");
		activeLink.setAttribute("aria-current", "page");
	}

	const setSidebarOpen = (open) => {
		appShell.classList.toggle("is-sidebar-open", open);
		sidebarToggle.setAttribute("aria-expanded", String(open));
		sidebarToggle.setAttribute("aria-label", open ? "Đóng điều hướng" : "Mở điều hướng");
		document.body.classList.toggle("sidebar-open", open);
	};

	sidebarToggle.addEventListener("click", () => {
		setSidebarOpen(sidebarToggle.getAttribute("aria-expanded") !== "true");
	});

	if (sidebarBackdrop instanceof HTMLButtonElement) {
		sidebarBackdrop.addEventListener("click", () => setSidebarOpen(false));
	}

	appShell.querySelectorAll(".sidebar-link").forEach((link) => {
		link.addEventListener("click", () => setSidebarOpen(false));
	});

	document.addEventListener("keydown", (event) => {
		if (event.key === "Escape" && appShell.classList.contains("is-sidebar-open")) {
			setSidebarOpen(false);
			sidebarToggle.focus();
		}
	});
}
