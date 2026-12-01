/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        navy: {
          950: '#050b1c',
          900: '#071126',
          800: '#0b1938',
          700: '#10244e',
          600: '#17346d',
        },
      },
      boxShadow: {
        glow: '0 0 24px rgba(56, 189, 248, 0.35)',
        'glow-green': '0 0 18px rgba(34, 197, 94, 0.45)',
        'glow-red': '0 0 18px rgba(239, 68, 68, 0.45)',
        'glow-violet': '0 0 18px rgba(168, 85, 247, 0.45)',
      },
    },
  },
  plugins: [],
};
