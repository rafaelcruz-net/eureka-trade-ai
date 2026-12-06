// 261206-frontend-redesign U1 (BR1.6, team.md Code Style): Tailwind CSS v4 through its PostCSS plugin; the theme and
// every other setting of Tailwind live in CSS (src/app/theme.css), so there is no tailwind.config.js.
const config = {
  plugins: {
    '@tailwindcss/postcss': {},
  },
};

export default config;
