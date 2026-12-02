import * as S from "./styles";

/** Painel da marca (esquerda) — wordmark, pitch e mascote Brainy. Login e nova senha. */
export default function BrandAside() {
  return (
    <S.Aside>
      <S.AsideLogo src="/brand/logo/brain-wordmark-branco.svg" alt="Brain" />
      <S.Pitch>
        <h2>A gestão escolar inteligente da sua instituição.</h2>
        <p>Acompanhe desempenho, frequência e comunicação — tudo em um só lugar, todos os dias.</p>
      </S.Pitch>
      <S.AsideFoot>© 2026 Brain · Gestão Escolar</S.AsideFoot>
      <S.Mascot src="/brand/brainy/brainy-front-rgb.png" alt="" aria-hidden />
    </S.Aside>
  );
}
