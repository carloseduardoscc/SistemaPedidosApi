package br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.validator;

import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.exception.RegistroDuplicadoException;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.infra.repository.PedidoRepository;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.infra.repository.UsuarioRepository;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.infra.security.services.SecurityService;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.Role;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.StatusPedido;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.Usuario;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.exception.RegraDeNegocioException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioValidatorTest {

    @Mock
    UsuarioRepository usuarioRepository;
    @Mock
    SecurityService securityService;
    @Mock
    PedidoRepository pedidoRepository;

    @InjectMocks
    UsuarioValidator usuarioValidator;

    @Test
    @DisplayName("Deve validar o cadastro de cliente como válido")
    void deveValidarCadastroComoValido(){
        // Preparando cenário
        Usuario usuario = new Usuario();
        usuario.setRole(Role.CLIENTE);
        String email = "cliente@email.com";
        usuario.setEmail(email);
        when(usuarioRepository.existsByEmail(email)).thenReturn(false);

        // Execução e verificação
        assertDoesNotThrow(() -> usuarioValidator.validarCadastro(usuario));

        // Verificação
        Mockito.verify(usuarioRepository, Mockito.atLeastOnce()).existsByEmail(email);
    }

    @Test
    @DisplayName("Deve lançar erro ao validar cadastro com usuário não ADMIN cadastrando um funcionário")
    void deveLancarErroAoValidarCadastroComUsuarioNaoAdminCadastrandoUmFuncionario(){
        // Preparando cenário
        Usuario usuario = new Usuario();
        usuario.setRole(Role.LOJISTA);
        String email = "lojista@email.com";
        usuario.setEmail(email);
        when(usuarioRepository.existsByEmail(email)).thenReturn(false);
        when(securityService.usuarioLogadoContemRole(Role.ADMIN)).thenReturn(false);

        // Execução
        var erro = catchThrowable(() -> usuarioValidator.validarCadastro(usuario));

        // Verificação
        assertThat(erro).isInstanceOf(AccessDeniedException.class);
        Mockito.verify(usuarioRepository, Mockito.atLeastOnce()).existsByEmail(email);
        Mockito.verify(securityService, Mockito.atLeastOnce()).usuarioLogadoContemRole(Role.ADMIN);
    }

    @Test
    @DisplayName("Deve lançar erro ao validar cadastro com email duplicado")
    void DeveLancarErroAoValidarCadastroComEmailDuplicado(){
        // Preparando cenário
        Usuario usuario = new Usuario();
        usuario.setRole(Role.CLIENTE);
        String email = "cliente@email.com";
        usuario.setEmail(email);
        when(usuarioRepository.existsByEmail(email)).thenReturn(true);

        // Execução
        var erro = catchThrowable(() -> usuarioValidator.validarCadastro(usuario));

        // Verificação
        assertThat(erro).isInstanceOf(RegistroDuplicadoException.class);
        Mockito.verify(usuarioRepository, Mockito.atLeastOnce()).existsByEmail(email);
    }

    @Test
    @DisplayName("Deve validar o cadastro de um funcionário por um ADMIN como válido")
    void DeveValidarOCadastroDeUmFuncionarioPorUmAdminComoValido(){
        // Preparando cenário
        Usuario usuario = new Usuario();
        usuario.setRole(Role.LOJISTA);
        String email = "lojista@email.com";
        usuario.setEmail(email);
        when(usuarioRepository.existsByEmail(email)).thenReturn(false);
        when(securityService.usuarioLogadoContemRole(Role.ADMIN)).thenReturn(true);

        // Execução e verificação
        assertDoesNotThrow(() -> usuarioValidator.validarCadastro(usuario));

        // Verificação
        Mockito.verify(usuarioRepository, Mockito.atLeastOnce()).existsByEmail(email);
        Mockito.verify(securityService, Mockito.atLeastOnce()).usuarioLogadoContemRole(Role.ADMIN);
    }

    @Test
    @DisplayName("Deve validar desativação como válida")
    void DeveValidarDesativacaoComoValida(){
        // Preparando cenário
        Usuario usuario = new Usuario();
        usuario.setAtivo(true);
        when(pedidoRepository.existsByClienteAndStatusIn(usuario, List.of(StatusPedido.PAGO, StatusPedido.ENVIADO, StatusPedido.PENDENTE))).thenReturn(false);

        // Execução e verificação
        assertDoesNotThrow(() -> usuarioValidator.validarDesativacao(usuario));
    }

    @Test
    @DisplayName("Deve lançar erro ao tentar validar desativação de usuário com pedidos pagos, enviados ou pendentes")
    void DeveLancarErroAoValidarDesativacaoDeUsuarioComPedidos(){
        // Preparando cenário
        Usuario usuario = new Usuario();
        usuario.setAtivo(true);
        when(pedidoRepository.existsByClienteAndStatusIn(usuario, List.of(StatusPedido.PAGO, StatusPedido.ENVIADO, StatusPedido.PENDENTE))).thenReturn(true);

        // Execução
        var erro = catchThrowable(() -> usuarioValidator.validarDesativacao(usuario));

        // Verificação
        assertThat(erro).isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    @DisplayName("Deve lançar erro ao tentar validar desativação de usuário já desativado")
    void DeveLancarErroAoValidarDesativacaoDeUsuarioJaDesativado(){
        // Preparando cenário
        Usuario usuario = new Usuario();
        usuario.setAtivo(false);

        // Execução
        var erro = catchThrowable(() -> usuarioValidator.validarDesativacao(usuario));

        // Verificação
        assertThat(erro).isInstanceOf(RegraDeNegocioException.class);
    }
}