export const MensagemDeErro = ({ message }: { message?: string }) =>
  message ? <div className="alert alert-danger py-2 small mb-3" role="alert">{message}</div> : null
