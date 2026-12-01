# syntax=docker/dockerfile:1
FROM httpd:2.4.66-alpine

# Ship our own config instead of editing the image's default one in place.
COPY conf/httpd.conf /usr/local/apache2/conf/httpd.conf
COPY --chown=www-data:www-data site/ /usr/local/apache2/htdocs/

# Unprivileged port, so the container never needs CAP_NET_BIND_SERVICE.
EXPOSE 8080

HEALTHCHECK --interval=10s --timeout=3s --start-period=5s --retries=3 \
  CMD ["wget", "-q", "-O", "/dev/null", "http://127.0.0.1:8080/health"]
