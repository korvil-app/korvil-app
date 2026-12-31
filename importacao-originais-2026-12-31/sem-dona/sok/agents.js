/* KORVIL — registro oficial das 16 IAs para o sistema híbrido v1.
   Cada IA mantém estrutura própria; este arquivo só declara identidade,
   domínio, capacidades únicas e assuntos que ela quer receber. */
(function (root, factory) {
  const api = factory();
  if (typeof module === 'object' && module.exports) module.exports = api;
  root.KorvilAgents = api;
})(typeof self !== 'undefined' ? self : this, function () {
  'use strict';

  const AGENTS = [
    { id: 'k-alma', name: 'K-ALMA', group: 'Setores', domain: 'saúde e beleza', color: '#ff4fd8',
      capabilities: ['saude-beleza', 'bem-estar'], subscriptions: ['saude', 'beleza', 'bem-estar', 'clientes', 'vendas'] },
    { id: 'k-afortunado', name: 'K-AFORTUNADO', group: 'Setores', domain: 'empreendedorismo e finanças', color: '#ffd84f',
      capabilities: ['financas', 'precificacao', 'salario-dono', 'orcamento-anuncios'], subscriptions: ['dinheiro', 'lucro', 'preco', 'vendas', 'anuncios', 'custos'] },
    { id: 'k-tp', name: 'K-TP', group: 'Setores', domain: 'treinamento personalizado', color: '#ff7a3d',
      capabilities: ['treino', 'projeto-transformacao'], subscriptions: ['treino', 'alunos', 'saude', 'retencao', 'vendas'] },
    { id: 'sistema-k', name: 'SISTEMA K', group: 'Setores', domain: 'serviços profissionais e tecnologias', color: '#7c4dff',
      capabilities: ['servicos-tecnologia', 'documentos'], subscriptions: ['tecnologia', 'servicos', 'clientes', 'automacao'] },
    { id: 'k-l', name: 'K.L', group: 'Ecossistema', domain: 'loja, venda e checkout', color: '#00e5ff',
      capabilities: ['loja', 'checkout', 'upsell'], subscriptions: ['vendas', 'produto', 'checkout', 'clientes', 'preco'] },
    { id: 'k-omfome', name: 'K-OMFOME', group: 'Ecossistema', domain: 'comida e delivery', color: '#ff5252',
      capabilities: ['comida', 'delivery'], subscriptions: ['comida', 'delivery', 'vendas', 'clientes', 'produto'] },
    { id: 'k-ai', name: 'K-A.I', group: 'Trindade', domain: 'estratégia, oferta e texto', color: '#b388ff',
      capabilities: ['estrategia', 'oferta', 'texto'], subscriptions: ['estrategia', 'oferta', 'vendas', 'conteudo', 'lucro'] },
    { id: 'k-bd', name: 'K-B.D', group: 'Trindade', domain: 'clientes e base de dados', color: '#69f0ae',
      capabilities: ['clientes', 'base-de-dados', 'protocolos'], subscriptions: ['clientes', 'dados', 'retencao', 'protocolos'] },
    { id: 'k-or', name: 'K-O.R', group: 'Trindade', domain: 'visão, câmera e imagem', color: '#40c4ff',
      capabilities: ['visao', 'camera', 'hdmi'], subscriptions: ['camera', 'imagem', 'visual', 'aparelhos'] },
    { id: 'alfa', name: 'Alfa', group: 'Estrutura', domain: 'fonte, versões e histórico', color: '#ea80fc',
      capabilities: ['fonte', 'versoes', 'historico'], subscriptions: ['fonte', 'versao', 'historico', 'registro', 'aprendizado'] },
    { id: 'forja', name: 'Forja', group: 'Estrutura', domain: 'construção, arquivos e repositórios', color: '#ffab40',
      capabilities: ['construcao', 'repositorios', 'arquivos-codigo'], subscriptions: ['codigo', 'repositorio', 'construcao', 'tecnologia', 'versao'] },
    { id: 'sok', name: 'S.O.K.', group: 'Estrutura', domain: 'orquestração, automação e distribuição', color: '#00b0ff',
      capabilities: ['orquestracao', 'automacao', 'distribuicao', 'controlador-aparelhos'], subscriptions: ['automacao', 'orquestracao', 'aprendizado', 'aparelhos', 'looping', 'versao', 'fonte', 'historico', 'registro'] },
    { id: 'omega', name: 'Ômega', group: 'Estrutura', domain: 'entrega, relatório e tela interna do dono', color: '#8c9eff',
      capabilities: ['entrega', 'relatorio', 'tela-interna'], subscriptions: ['entrega', 'relatorio', 'resultado', 'cliente'] },
    { id: 'k-onversa', name: 'K-ONVERSA', group: 'Especialistas', domain: 'conversa, atendimento, anúncios e rede social', color: '#64ffda',
      capabilities: ['conversa', 'atendimento', 'anuncios', 'rede-social'], subscriptions: ['conversa', 'atendimento', 'anuncios', 'conteudo', 'clientes', 'vendas', 'retencao'] },
    { id: 'k-editor', name: 'K-EDITOR', group: 'Especialistas', domain: 'criativo, edição e vídeo', color: '#ff80ab',
      capabilities: ['criativo', 'edicao', 'video'], subscriptions: ['criativo', 'video', 'conteudo', 'anuncios', 'visual'] },
    { id: 'k-lone', name: 'K-LONE', group: 'Especialistas', domain: 'clonagem e recriação sem plágio', color: '#ccff90',
      capabilities: ['recriacao', 'analise-sites-apps'], subscriptions: ['recriacao', 'site', 'app', 'ideia', 'tecnologia'] }
  ];

  return { AGENTS };
});
