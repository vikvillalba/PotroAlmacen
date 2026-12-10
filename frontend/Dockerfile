# ---- Compilación ----
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
# VITE_API_URL queda vacío: el front llama a /api en el mismo origen y nginx lo manda al backend.
RUN npm run build

# ---- Servidor ----
FROM nginx:1.28-alpine
COPY nginx/prod.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80