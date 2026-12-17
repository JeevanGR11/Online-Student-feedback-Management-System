# Lightweight Nginx container for static HTML/CSS/JS frontend and /api reverse proxy
FROM nginx:1.27-alpine

# Remove default welcome page and site config (keeps Nginx 50x.html intact)
RUN rm -f /usr/share/nginx/html/index.html /etc/nginx/conf.d/default.conf

# Apply custom static serving + backend API reverse proxy configuration
COPY nginx.conf /etc/nginx/conf.d/default.conf

# Copy only frontend web assets (do not expose Dockerfile or nginx.conf over HTTP)
COPY index.html /usr/share/nginx/html/index.html
COPY css/ /usr/share/nginx/html/css/
COPY js/ /usr/share/nginx/html/js/
COPY pages/ /usr/share/nginx/html/pages/
COPY assets/ /usr/share/nginx/html/assets/

# Strip localhost development fallback from container production image
RUN sed -i '/\/\/ DEV_ONLY_START/,/\/\/ DEV_ONLY_END/d' /usr/share/nginx/html/js/config.js

EXPOSE 80

HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
  CMD wget -qO- http://127.0.0.1:80/ >/dev/null 2>&1 || exit 1

CMD ["nginx", "-g", "daemon off;"]
