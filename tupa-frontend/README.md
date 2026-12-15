# TUPA UNSAAC – Frontend

React 19 · Vite 6 · React Router (HashRouter)

## Ejecutar en local
```
npm install
npm run dev        # http://localhost:5173
```
El backend debe estar en http://localhost:8080 (o definir `VITE_API_URL`, ver `.env.example`).

## Pruebas y compilación
```
npm test           # Vitest: 30 pruebas
npm run build      # genera la carpeta dist/ (sitio estático)
```

## Publicar (Vercel / Netlify / Render Static)
- Build command: `npm run build` · Publish directory: `dist`
- Variable de entorno de compilación: `VITE_API_URL=https://URL-DE-TU-BACKEND`
- Usa rutas con `#`, así que no necesita reglas de reescritura.
