// Sentinela: busca instantânea e filtros da lista de vagas (roda só no navegador, nada é enviado).
//
// Os filtros podem ser COMBINADOS. Cada botão pertence a um grupo:
//   novas · tecnologia (Java) · nivel (Júnior, Estágio) · modalidade (Presencial, Home office, Híbrido)
// Entre grupos diferentes vale "E": Java + Júnior = vagas de Java QUE SÃO júnior.
// Dentro do mesmo grupo vale "OU": Júnior + Estágio = vagas júnior OU de estágio.
// "Todas" limpa os filtros.
(function () {
    'use strict';

    var campo = document.getElementById('busca');
    var cartoes = Array.prototype.slice.call(document.querySelectorAll('.vaga'));
    var botoes = Array.prototype.slice.call(document.querySelectorAll('.filtro'));
    var resultado = document.getElementById('resultado');
    var semResultado = document.getElementById('sem-resultado');
    if (!campo || cartoes.length === 0) {
        return;
    }

    var CHAVE = 'sentinela-filtros:' + location.pathname;
    var ativos = {}; // nome do filtro -> true

    /** "Corumbá" e "corumba" valem a mesma coisa na busca. */
    function normalizar(texto) {
        return (texto || '').toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '');
    }

    // Prepara o texto de cada cartão uma vez só.
    cartoes.forEach(function (c) {
        c._busca = normalizar(c.getAttribute('data-busca'));
    });

    /** O cartão combina com UM filtro? */
    function combina(c, filtro) {
        switch (filtro) {
            case 'novas': return c.getAttribute('data-nova') === 'true';
            case 'java': return c.getAttribute('data-java') === 'true';
            case 'junior':
            case 'estagio': return c.getAttribute('data-nivel') === filtro;
            default: return c.getAttribute('data-modalidade') === filtro; // presencial, remoto, hibrido
        }
    }

    /** Filtros ativos agrupados: { nivel: ['junior', 'estagio'], tecnologia: ['java'] } */
    function gruposAtivos() {
        var grupos = {};
        botoes.forEach(function (b) {
            var nome = b.getAttribute('data-filtro');
            if (ativos[nome]) {
                var g = b.getAttribute('data-grupo');
                (grupos[g] = grupos[g] || []).push(nome);
            }
        });
        return grupos;
    }

    /** Passa se, em cada grupo ativo, combinar com pelo menos um dos filtros escolhidos. */
    function passaNosFiltros(c, grupos) {
        return Object.keys(grupos).every(function (g) {
            return grupos[g].some(function (f) { return combina(c, f); });
        });
    }

    function aplicar() {
        var palavras = normalizar(campo.value).split(/\s+/).filter(Boolean);
        var grupos = gruposAtivos();
        var algumFiltro = Object.keys(grupos).length > 0;
        var visiveis = 0;
        cartoes.forEach(function (c) {
            var mostra = passaNosFiltros(c, grupos)
                && palavras.every(function (p) { return c._busca.indexOf(p) >= 0; });
            c.hidden = !mostra;
            if (mostra) visiveis++;
        });
        resultado.textContent = palavras.length > 0 || algumFiltro
            ? visiveis + (visiveis === 1 ? ' vaga encontrada' : ' vagas encontradas') + ' de ' + cartoes.length
            : '';
        semResultado.hidden = visiveis > 0;

        botoes.forEach(function (b) {
            var nome = b.getAttribute('data-filtro');
            var ligado = nome === 'todas' ? !algumFiltro : !!ativos[nome];
            b.setAttribute('aria-pressed', String(ligado));
        });
        try { sessionStorage.setItem(CHAVE, JSON.stringify(Object.keys(ativos))); } catch (e) { /* sem armazenamento */ }
    }

    botoes.forEach(function (b) {
        b.addEventListener('click', function () {
            var nome = b.getAttribute('data-filtro');
            if (nome === 'todas') {
                ativos = {};
            } else if (ativos[nome]) {
                delete ativos[nome]; // clicar de novo desliga
            } else {
                ativos[nome] = true;
            }
            aplicar();
        });
    });
    campo.addEventListener('input', aplicar);

    // Atalho: "/" vai direto para a busca; Esc limpa.
    document.addEventListener('keydown', function (e) {
        if (e.key === '/' && document.activeElement !== campo && !/INPUT|TEXTAREA/.test(document.activeElement.tagName)) {
            e.preventDefault();
            campo.focus();
        } else if (e.key === 'Escape' && document.activeElement === campo) {
            campo.value = '';
            aplicar();
        }
    });

    // Mantém os filtros escolhidos ao voltar de uma favorita (a página recarrega).
    try {
        var salvos = JSON.parse(sessionStorage.getItem(CHAVE) || '[]');
        salvos.forEach(function (nome) {
            var existe = botoes.some(function (b) { return b.getAttribute('data-filtro') === nome; });
            if (existe && nome !== 'todas') ativos[nome] = true;
        });
    } catch (e) { /* ignora */ }
    aplicar();
})();
