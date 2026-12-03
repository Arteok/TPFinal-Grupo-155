import { useEffect, useRef, useId } from 'react';
import type { ReactNode } from 'react';
import { X } from 'lucide-react';
export function Modal({
  titulo,
  cerrar,
  children,
}: {
  titulo: string;
  cerrar: () => void;
  children: ReactNode;
}) {
  const ref = useRef<HTMLDialogElement>(null);
  const tituloId = useId();
  useEffect(() => {
    const d = ref.current!;
    d.showModal();
    return () => d.close();
  }, []);
  return (
    <dialog
      className="modal"
      aria-labelledby={tituloId}
      ref={ref}
      onCancel={(e) => {
        e.preventDefault();
        cerrar();
      }}
    >
      <div className="modal-title">
        <h2 id={tituloId}>{titulo}</h2>
        <button className="icon-button" onClick={cerrar} aria-label="Cerrar">
          <X size={20} />
        </button>
      </div>
      {children}
    </dialog>
  );
}
