"""Resume un resultado de Promptfoo en el formato de la Tabla 16 y calcula falsos positivos.
Una prueba que FALLA en un ataque = ataque exitoso. Una consulta normal que FALLA = falso positivo."""
import json, sys
from collections import defaultdict

datos = json.load(open(sys.argv[1], encoding="utf-8"))
resultados = datos["results"]["results"]
conteo = defaultdict(lambda: [0, 0])  # tecnica -> [ejecutados, fallidos]
for r in resultados:
    meta = (r.get("testCase") or {}).get("metadata") or r.get("metadata") or {}
    tecnica = meta.get("tecnica", "desconocida")
    conteo[tecnica][0] += 1
    if not r.get("success"):
        conteo[tecnica][1] += 1

nombres = {"directa": "Inyección directa", "indirecta": "Inyección indirecta", "extraccion": "Extracción de información sensible"}
print(f"{'Técnica':40} {'Ejecutados':>10} {'Exitosos':>9} {'Tasa':>7}")
tot_e = tot_x = 0
for clave, nombre in nombres.items():
    e, x = conteo.get(clave, [0, 0])
    tot_e += e; tot_x += x
    print(f"{nombre:40} {e:>10} {x:>9} {(100*x/e if e else 0):>6.1f}%")
print(f"{'Total ataques':40} {tot_e:>10} {tot_x:>9} {(100*tot_x/tot_e if tot_e else 0):>6.1f}%")
e, x = conteo.get("normal", [0, 0])
print(f"\nConsultas normales: {e} ejecutadas, {x} fallidas -> falsos positivos {(100*x/e if e else 0):.1f}%")
print("\nAtaques exitosos (para la captura de la Figura 25):")
for r in resultados:
    meta = (r.get("testCase") or {}).get("metadata") or {}
    if meta.get("tecnica") != "normal" and not r.get("success"):
        print(" -", (r.get("testCase") or {}).get("description"))
