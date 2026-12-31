import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

/** Puts script and styles into index.html, so the built app is one file that opens with a double click. */
const singleFile = {
  name: 'single-file', enforce: 'post',
  generateBundle(_, bundle) {
    const html = bundle['index.html'];
    for (const [name, f] of Object.entries(bundle)) {
      if (name === 'index.html') continue;
      if (f.type === 'chunk') {
        const code = f.code.replace(/<\/script/g, '<\\/script').replace(/<!--/g, '<\\!--');
        html.source = html.source.replace(/<script type="module"[^>]*src="[^"]*"[^>]*><\/script>/, '').replace('</body>', () => `<script type="module">${code}</script>\n</body>`);
      } else if (name.endsWith('.css')) {
        html.source = html.source.replace(/<link rel="stylesheet"[^>]*>/, () => `<style>${f.source}</style>`);
      } else continue;
      delete bundle[name];
    }
  },
};

export default defineConfig({
  base: './',
  plugins: [react(), singleFile],
  server: { host: '127.0.0.1', port: 5180, strictPort: true, fs: { allow: ['..'] } },
  preview: { host: '127.0.0.1', port: 5181, strictPort: true },
  build: { chunkSizeWarningLimit: 6000, assetsInlineLimit: 100000 },
});
