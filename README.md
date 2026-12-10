# Despertar (Fabric 1.21.1) — servidor + cliente

Instalar el MISMO .jar en el servidor y en los clientes (launcher/modpack).
- El servidor detecta la primera vez que un jugador entra (guarda UUIDs en <mundo>/despertar_vistos.txt)
  y le manda la orden. Si el cliente no tiene el mod, no se marca como visto.
- El cliente dibuja todo: cámara, desenfoque, párpados, manos, textos y voz (solo lo ve ese jugador).
- Mientras dura, el servidor le da Resistencia máxima (no recibe daño).

Comandos (op nivel 2):
  /despertar                      -> te la pone a ti
  /despertar reproducir <jugadores>
  /despertar reset                -> todos la vuelven a ver al entrar

Audio (ya incluido): assets/despertar/sounds/voz.ogg, respiracion.ogg, zumbido.ogg, musica.ogg (ver LEEME.txt)
Volúmenes y momentos: constantes VOL_* / VOZ_TICK / RESP_TICKS en Despertar.java
Subtítulos (apagados por defecto): SUBTITULOS en Despertar.java; textos en assets/despertar/lang/en_us.json
Tiempos, giros de cabeza, manos: Despertar.java (líneas de tiempo al inicio).

Compilar: sube a GitHub; el workflow genera el .jar en Actions -> Artifacts.

Gateo: Despertar.java (CRAWL_IMPULSO = cuánto avanza, CRAWL_CICLO = velocidad de los tirones)
       HeldItemRendererMixin.transformar() = posición de las manos/brazos
