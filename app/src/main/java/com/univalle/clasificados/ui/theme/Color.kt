package com.univalle.clasificados.ui.theme

import androidx.compose.ui.graphics.Color

// Tokens de color de Figma (GUIA_DESARROLLO.md, sección 1.9).

// Tema claro
val PrimarioClaro = Color(0xFF2563EB)
val PrimarioSuaveClaro = Color(0xFFDBEAFE)
val SobrePrimarioClaro = Color(0xFFFFFFFF)
val PublicarClaro = Color(0xFF16A34A)
val FondoClaro = Color(0xFFF9FAFB)
val SuperficieClaro = Color(0xFFFFFFFF)
val SuperficieVarianteClaro = Color(0xFFF3F4F6)
val TextoClaro = Color(0xFF111827)
val TextoSecundarioClaro = Color(0xFF6B7280)
val BordeClaro = Color(0xFFE5E7EB)
val ErrorClaro = Color(0xFFDC2626)
val ExitoClaro = Color(0xFF16A34A)

// Tema oscuro
val PrimarioOscuro = Color(0xFF3B82F6)
val PrimarioSuaveOscuro = Color(0xFF1E3A5F)
val SobrePrimarioOscuro = Color(0xFFFFFFFF)
val PublicarOscuro = Color(0xFF22C55E)
val FondoOscuro = Color(0xFF0B0F19)
val SuperficieOscuro = Color(0xFF161B26)
val SuperficieVarianteOscuro = Color(0xFF1F2937)
val TextoOscuro = Color(0xFFF9FAFB)
val TextoSecundarioOscuro = Color(0xFF9CA3AF)
val BordeOscuro = Color(0xFF2D3748)
val ErrorOscuro = Color(0xFFF87171)
val ExitoOscuro = Color(0xFF4ADE80)

// Ícono gris de la tarjeta «Más categorías» (HU-06). El claro es el de Figma (pantalla 03);
// el oscuro usa texto-secundario porque esa tarjeta no aparece en la 04 oscura.
val IconoNeutroClaro = Color(0xFF4B5563)
val IconoNeutroOscuro = TextoSecundarioOscuro

// Encabezado de Inicio v5 (HU-24 · Nuevo encabezado y mosaico de categorías en Inicio), tomados de
// la tarjeta y de las imágenes de DOCUMENTACION/Diseno Inicio v5: degradado diagonal del fondo y
// color de «Clasificados» en el encabezado.
val EncabezadoInicioClaroDesde = PrimarioClaro
val EncabezadoInicioClaroHasta = Color(0xFF1D4ED8)
val EncabezadoInicioOscuroDesde = PrimarioSuaveOscuro
val EncabezadoInicioOscuroHasta = Color(0xFF172A45)
val MarcaEncabezadoClaro = PrimarioSuaveClaro
val MarcaEncabezadoOscuro = Color(0xFF93C5FD)
