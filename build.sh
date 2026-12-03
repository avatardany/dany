#!/bin/sh
# Genera index.html (página completa para abrir en cualquier navegador) a partir de cotizador.html
{
  printf '<!doctype html><html lang="es"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover"><style>body{margin:0}[hidden]{display:none!important}</style></head><body>\n'
  cat cotizador.html
  printf '</body></html>\n'
} > index.html
