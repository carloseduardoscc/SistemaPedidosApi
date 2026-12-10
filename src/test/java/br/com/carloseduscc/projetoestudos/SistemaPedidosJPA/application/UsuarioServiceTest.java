package br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application;

import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.comand.AtualizarDadosUsuarioCommand;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.dto.pedido.AbrirPedidoResponseDTO;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.dto.usuario.UsuarioDTO;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.exception.NaoEncontradoException;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.mapper.PedidoMapper;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.mapper.UsuarioMapper;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.application.validator.UsuarioValidator;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.infra.repository.PedidoRepository;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.infra.repository.UsuarioRepository;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.Pedido;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.Role;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.StatusPedido;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.Usuario;
import br.com.carloseduscc.projetoestudos.SistemaPedidosJPA.model.exception.RegraDeNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @InjectMocks
    UsuarioService usuarioService;
    @Mock
    UsuarioRepository usuarioRepository;
    @Mock
    UsuarioMapper usuarioMapper;
    @Mock
    UsuarioValidator usuarioValidator;
    @Mock
    PedidoRepository pedidoRepository;
    @Mock
    PedidoMapper pedidoMapper;


    UUID id;
    Usuario usuario;
    UsuarioDTO userDTOExpected;

    @BeforeEach
    void setup(){
        id = UUID.randomUUID();
        usuario  = new Usuario(
                id,
                "nome teste",
                "teste@email.com",
                "password",
                Role.CLIENTE,
                new ArrayList<>(),
                true,
                LocalDateTime.now().minusDays(3),
                LocalDateTime.now().minusDays(3),
                id,
                0L
        );
        userDTOExpected = new UsuarioDTO(
                id,
                "nome teste",
                "teste@email.com",
                Role.CLIENTE,
                true
        );
    }

    @Test
    @DisplayName("Deve buscar detalhes do usuário")
    void deveBuscarDetalhesDoUsuario(){
        // Preparando cenário
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(usuario));
        when(usuarioMapper.toDTO(usuario)).thenReturn(userDTOExpected);

        // Execução
        UsuarioDTO usuarioDTO = usuarioService.buscarDetalhes(id);

        // Verificação
        assertThat(usuarioDTO).isEqualTo(userDTOExpected);
    }

    @Test
    @DisplayName("Deve lançar erro ao não encontrar usuário")
    void deveLancarErroAoNaoEncontrarUsuario(){
        // Preparando cenário
        when(usuarioRepository.findById(id)).thenReturn(Optional.empty());

        // Execução
        var erro = catchThrowable(() -> usuarioService.buscarDetalhes(id));

        // Verificação
        assertThat(erro).isInstanceOf(NaoEncontradoException.class);
    }

    @Test
    @DisplayName("Deve pesquisar listagem")
    void devePesquisarListagem(){
        // Preparando cenário
        Usuario usuario1 = new Usuario();
        usuario1.setNome("nome teste 1");
        Usuario usuario2 = new Usuario();
        usuario2.setNome("nome teste 2");

        UsuarioDTO usuarioDTO1 = new UsuarioDTO(
                UUID.randomUUID(),
                "nome teste 1",
                "teste1@email.com",
                Role.CLIENTE,
                true
        );
        UsuarioDTO usuarioDTO2 = new UsuarioDTO(
                UUID.randomUUID(),
                "nome teste 2",
                "teste2@email.com",
                Role.CLIENTE,
                true
        );

        List<Usuario> usuarios = List.of(usuario1, usuario2);
        PageRequest pageRequest = PageRequest.of(0, 10);
        Page<Usuario> expectedPageReturn = new PageImpl<>(
                usuarios,
                pageRequest,
                usuarios.size()
        );

        when(usuarioRepository.findAll(any(Specification.class), any(PageRequest.class))).thenReturn(expectedPageReturn);
        when(usuarioMapper.toDTO(usuario1)).thenReturn(usuarioDTO1);
        when(usuarioMapper.toDTO(usuario2)).thenReturn(usuarioDTO2);

        // Execução
        Page<UsuarioDTO> pagina = usuarioService.pesquisarListagem("a", "e", 0, 10);

        // Verificação
        assertThat(pagina.getContent()).containsExactly(usuarioDTO1, usuarioDTO2);
        assertThat(pagina.getTotalElements()).isEqualTo(2);
        assertThat(pagina.getNumber()).isZero();
        assertThat(pagina.getSize()).isEqualTo(10);
        verify(usuarioRepository).findAll(any(Specification.class), any(PageRequest.class));
        verify(usuarioMapper).toDTO(usuario1);
        verify(usuarioMapper).toDTO(usuario2);
    }

    @Test
    @DisplayName("Deve buscar detalhes do usuário logado")
    void deveBuscarDetalhesDoUsuarioLogado() {
        // Preparando cenário
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(usuario, null, List.of())
        );
        when(usuarioMapper.toDTO(usuario)).thenReturn(userDTOExpected);

        try {
            // Execução
            UsuarioDTO usuarioDTO = usuarioService.buscarDetalhesUsuarioLogado();

            // Verificação
            assertThat(usuarioDTO).isEqualTo(userDTOExpected);
            verify(usuarioMapper).toDTO(usuario);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    @DisplayName("Deve atualizar os dados do usuário")
    void deveAtualizarOsDadosDoUsuario(){
        // Preparando cenário
        AtualizarDadosUsuarioCommand dadosAtualizados = new AtualizarDadosUsuarioCommand(
                "nome atualizado",
                "email.atualizado@email.com"
        );
        when(usuarioRepository.findById(id)).thenReturn(Optional.ofNullable(usuario));

        // Execução
        usuarioService.atualizarDados(dadosAtualizados, id);

        // Verificação
        assertThat(usuario.getNome()).isEqualTo("nome atualizado");
        assertThat(usuario.getEmail()).isEqualTo("email.atualizado@email.com");
        verify(usuarioValidator).validarEmailJaExiste(usuario.getEmail());
    }

    @Test
    @DisplayName("Deve lançar erro ao tentar atualizar usuário inexistente")
    void deveLancarErroAoTentarAtualizarUsuarioInexistente(){
        // Preparando cenário
        UUID idInexistente = UUID.randomUUID();
        when(usuarioRepository.findById(idInexistente)).thenReturn(Optional.empty());
        AtualizarDadosUsuarioCommand dadosAtualizados = new AtualizarDadosUsuarioCommand(null, null);

        // Execução
        var erro = catchThrowable(() -> usuarioService.atualizarDados(dadosAtualizados, idInexistente));

        // Verificação
        assertThat(erro).isInstanceOf(NaoEncontradoException.class);
    }

    @Test
    @DisplayName("Deve abrir novo pedido para o usuário")
    void deveAbrirNovoPedidoParaOUsuario(){
        // Preparando cenário
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(usuario));
        when(pedidoRepository.existsByClienteAndStatus(usuario, StatusPedido.PENDENTE)).thenReturn(false);
        Pedido pedidoSalvoEsperado = new Pedido();
        when(pedidoRepository.save(any())).thenReturn(pedidoSalvoEsperado);
        AbrirPedidoResponseDTO expectedResponse = new AbrirPedidoResponseDTO(id);
        when(pedidoMapper.toAbrirPedidoResponseDto(pedidoSalvoEsperado)).thenReturn(expectedResponse);

        // Execução
        AbrirPedidoResponseDTO response = usuarioService.abrirNovoPedido(id);

        //Verificação
        assertThat(response).isEqualTo(expectedResponse);
        verify(pedidoRepository).save(any());
    }

    @Test
    @DisplayName("Deve lançar erro ao abrir novo pedido a um usuário já com pedido pendente")
    void DeveLancarErroAoAbrirNovoPedidoAUmUsuarioJaComPedidoPendente(){
        // Preparando cenário
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(usuario));
        when(pedidoRepository.existsByClienteAndStatus(usuario, StatusPedido.PENDENTE)).thenReturn(true);

        // Execução
        var erro = catchThrowable(() -> usuarioService.abrirNovoPedido(id));

        //Verificação
        assertThat(erro).isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    @DisplayName("Deve lançar erro ao abrir pedido para usuário inexistente")
    void deveLancarErroAoAbrirPedidoParaUsuarioInexistente(){
        // Preparando cenário
        when(usuarioRepository.findById(id)).thenReturn(Optional.empty());

        // Execução
        var erro = catchThrowable(() -> usuarioService.abrirNovoPedido(id));

        //Verificação
        assertThat(erro).isInstanceOf(NaoEncontradoException.class);
    }

    @Test
    @DisplayName("Deve desativar usuário")
    void deveDesativarUsuario(){
        // Preparando cenário
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(usuario));

        // Execução
        usuarioService.desativarUsuario(id);

        // Verificação
        assertThat(usuario.getAtivo()).isFalse();
    }

    @Test
    @DisplayName("Deve lançar erro ao tentar desativar usuário inexistente")
    void deveLancarErroAoTentarDesativarUsuarioInexistente(){
        // Preparando cenário
        when(usuarioRepository.findById(id)).thenReturn(Optional.empty());

        // Execução
        var erro = catchThrowable(() -> usuarioService.desativarUsuario(id));

        // Verificação
        assertThat(erro).isInstanceOf(NaoEncontradoException.class);
    }
}