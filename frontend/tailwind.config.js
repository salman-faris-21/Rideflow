/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      fontFamily: {
        sans: ['"Source Sans 3"', 'ui-sans-serif', 'system-ui', 'sans-serif'],
        display: ['Fraunces', 'ui-serif', 'Georgia', 'serif'],
      },
      colors: {
        paper: '#f4f0e8',
        card: '#fffdf8',
        ink: '#1c1917',
        mute: '#78716c',
        line: '#e4dcd0',
        pine: '#0f6e56',
      },
    },
  },
  plugins: [],
}
