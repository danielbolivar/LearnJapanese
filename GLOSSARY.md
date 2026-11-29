# Glosario

Vocabulario del dominio de LearnJapanese. Sin detalles de implementación.

## Aprendizaje

**Palabra**: una entrada de la lista de frecuencia (lema), con su lectura y significado.
_Evitar_: tarjeta, ítem.

**Lista de frecuencia**: las ~2.000 palabras más usadas del japonés **hablado**, en orden de frecuencia.

**Palabra conocida**: una palabra que el usuario ha entendido en varias frases distintas, a lo largo de días distintos.
_Evitar_: palabra aprendida, palabra dominada.

**Palabra nueva**: la única palabra no conocida de una frase i+1.

**Frase i+1**: frase corta en japonés en la que el usuario conoce todas las palabras menos una (la palabra nueva). Se escucha primero y se revela después.

**Revelar**: mostrar el texto y el significado de una frase después de escucharla.

**Cobertura**: porcentaje del japonés hablado cotidiano que cubren las palabras conocidas, según la lista de frecuencia.

**Prueba de ubicación**: prueba de audio de unos 2 minutos, al empezar, que marca como conocidas las palabras que el usuario ya entiende. No cambia el camino: solo decide dónde empieza.

## Hábito

**Sesión**: una tanda corta de escucha que el usuario empieza y completa. Completar una sesión cumple el día.

**Racha**: días seguidos en los que el usuario completó al menos una sesión.

**Freeze**: día sin sesión que no rompe la racha. Es automático: no se gana, no se gasta, no se compra. Se toleran hasta 3 días seguidos sin sesión; el cuarto día seguido rompe la racha. La racha motiva, no castiga.
_Evitar_: protector, vida.

**Camino**: la ruta de progreso por bloques de la lista de frecuencia, donde cada parada es una sesión. Sin candados.
