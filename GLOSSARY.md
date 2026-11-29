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

**Racha**: días seguidos en los que el usuario cumplió su día.

**Freeze**: protector que mantiene la racha viva un día en que el usuario no cumplió. Máximo 3 guardados.
