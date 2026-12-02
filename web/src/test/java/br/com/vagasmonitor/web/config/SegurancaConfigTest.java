package br.com.vagasmonitor.web.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SegurancaConfigTest {

    @Test
    void semLoginSoQuandoRestritoAoProprioPc() {
        assertThat(SegurancaConfig.somenteEstePc("127.0.0.1")).isTrue();
        assertThat(SegurancaConfig.somenteEstePc("localhost")).isTrue();
        assertThat(SegurancaConfig.somenteEstePc("::1")).isTrue();
        assertThat(SegurancaConfig.somenteEstePc("")).isFalse();          // todas as redes
        assertThat(SegurancaConfig.somenteEstePc("0.0.0.0")).isFalse();
        assertThat(SegurancaConfig.somenteEstePc("192.168.0.10")).isFalse();
    }
}
