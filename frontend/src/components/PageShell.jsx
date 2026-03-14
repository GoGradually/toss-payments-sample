import { Link } from 'react-router-dom';

export function PageShell({ eyebrow, title, description, children, backToHome = false }) {
  return (
    <main className="page-shell">
      <section className="page-hero">
        <p className="eyebrow">{eyebrow}</p>
        <h1>{title}</h1>
        {description ? <p className="lede">{description}</p> : null}
        {backToHome ? (
          <Link className="back-link" to="/">
            체크아웃으로 돌아가기
          </Link>
        ) : null}
      </section>
      {children}
    </main>
  );
}

