// Sentinela: busca instantânea e filtros da lista de vagas (roda só no navegador, nada é enviado).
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

    var CHAVE = 'sentinela-filtro:' + location.pathname;
    var filtro = 'todas';

    /** "Corumbá" e "corumba" valem a mesma coisa na busca. */
    function normalizar(texto) {
        return (texto || '').toLowerCase().normalize('NFD').replace(/[̀-ͯ]/g, '');
    }

    // Prepara o texto de cada cartão uma vez só.
    cartoes.forEach(function (c) {
        c._busca = normalizar(c.getAttribute('data-busca'));
    });

    function passaNoFiltro(c) {
        if (filtro === 'todas') return true;
        if (filtro === 'novas') return c.getAttribute('data-nova') === 'true';
        return c.getAttribute('data-modalidade') === filtro;
    }

    function aplicar() {
        var palavras = normalizar(campo.value).split(/\s+/).filter(Boolean);
        var visiveis = 0;
        cartoes.forEach(function (c) {
            var mostra = passaNoFiltro(c) && palavras.every(function (p) { return c._busca.indexOf(p) >= 0; });
            c.hidden = !mostra;
            if (mostra) visiveis++;
        });
        var filtrando = palavras.length > 0 || filtro !== 'todas';
        resultado.textContent = filtrando
            ? visiveis + (visiveis === 1 ? ' vaga encontrada' : ' vagas encontradas') + ' de ' + cartoes.length
            : '';
        semResultado.hidden = visiveis > 0;
    }

    function escolher(nome) {
        filtro = nome;
        botoes.forEach(function (b) {
            b.setAttribute('aria-pressed', String(b.getAttribute('data-filtro') === nome));
        });
        try { sessionStorage.setItem(CHAVE, nome); } catch (e) { /* navegador sem armazenamento */ }
        aplicar();
    }

    botoes.forEach(function (b) {
        b.addEventListener('click', function () { escolher(b.getAttribute('data-filtro')); });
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

    // Mantém o filtro escolhido ao voltar de uma favorita (a página recarrega).
    var salvo = null;
    try { salvo = sessionStorage.getItem(CHAVE); } catch (e) { /* ignora */ }
    var existe = botoes.some(function (b) { return b.getAttribute('data-filtro') === salvo; });
    escolher(existe ? salvo : 'todas');
})();
