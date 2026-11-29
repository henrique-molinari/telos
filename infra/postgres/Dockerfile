# PostgreSQL da Telos: a imagem oficial fixada por digest, com os pacotes do sistema que têm correção publicada.
FROM postgres:17-alpine@sha256:f9cf3e1f0066f0eb0c48707d864f0ac5941e9ff454a072077d97a4d278d07d73
RUN apk upgrade --no-cache libcrypto3 libssl3 libxml2
