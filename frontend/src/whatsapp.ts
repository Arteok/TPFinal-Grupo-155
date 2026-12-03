export function enlaceWhatsapp(telefono: string, texto: string) {
  return `https://wa.me/${telefono.replace(/\D/g, '')}?text=${encodeURIComponent(texto)}`;
}
