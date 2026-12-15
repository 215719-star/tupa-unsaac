// Las fechas llegan del servidor como "dd/MM/yyyy HH:mm"
export const aDia = (f) => `${f.slice(6, 10)}-${f.slice(3, 5)}-${f.slice(0, 2)}`;   // yyyy-MM-dd, se puede comparar
export const enRango = (f, desde, hasta) => (!desde || aDia(f) >= desde) && (!hasta || aDia(f) <= hasta);
