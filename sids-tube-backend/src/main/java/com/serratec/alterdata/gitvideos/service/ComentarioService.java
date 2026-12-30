package com.serratec.alterdata.gitvideos.service;

import com.serratec.alterdata.gitvideos.dto.ComentarioRequestDto;
import com.serratec.alterdata.gitvideos.dto.ComentarioResponseDto;
import com.serratec.alterdata.gitvideos.model.Comentario;
import com.serratec.alterdata.gitvideos.model.Usuario;
import com.serratec.alterdata.gitvideos.model.Video;
import com.serratec.alterdata.gitvideos.repository.ComentarioRepository;
import com.serratec.alterdata.gitvideos.repository.UsuarioRepository;
import com.serratec.alterdata.gitvideos.repository.VideoRepository;
import com.serratec.alterdata.gitvideos.security.UserDetailsImpl;
import com.serratec.alterdata.gitvideos.security.UsuarioLogado;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ComentarioService {

    private final ComentarioRepository comentarioRepository;
    private final UsuarioRepository usuarioRepository;
    private final VideoRepository videoRepository;

    public ComentarioService(ComentarioRepository comentarioRepository,
                             UsuarioRepository usuarioRepository,
                             VideoRepository videoRepository) {
        this.comentarioRepository = comentarioRepository;
        this.usuarioRepository = usuarioRepository;
        this.videoRepository = videoRepository;
    }

    public ComentarioResponseDto criarComentario(Long videoId, ComentarioRequestDto dto, UserDetailsImpl logado) {
        String texto = validarTexto(dto.texto());

        // O autor é sempre quem está logado; o usuarioId do corpo é ignorado
        Usuario usuario = usuarioRepository.findById(logado.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuário não encontrado"));

        Video video = videoRepository.findById(videoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vídeo não encontrado"));

        Comentario comentario = new Comentario(video, usuario, texto);
        comentarioRepository.save(comentario);

        return toResponse(comentario);
    }

    public List<ComentarioResponseDto> listarComentariosPublicos(Long videoId) {
        return comentarioRepository.findByVideoIdAndPublicoTrue(videoId).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public List<ComentarioResponseDto> listarPendentes() {
        return comentarioRepository.findByPublicoFalse().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public void aprovarComentario(Long id) {
        Comentario comentario = buscar(id);
        comentario.setPublico(true);
        comentarioRepository.save(comentario);
    }

    public List<ComentarioResponseDto> listarPorUsuario(Long usuarioId, UserDetailsImpl logado) {
        UsuarioLogado.exigirDonoOuGestor(logado, usuarioId);

        return comentarioRepository.findByUsuarioId(usuarioId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public ComentarioResponseDto buscarPorId(Long id, UserDetailsImpl logado) {
        Comentario comentario = buscar(id);
        if (!Boolean.TRUE.equals(comentario.getPublico())) {
            UsuarioLogado.exigirDonoOuGestor(logado, comentario.getUsuario().getId());
        }
        return toResponse(comentario);
    }

    public ComentarioResponseDto atualizar(Long id, ComentarioRequestDto dto, UserDetailsImpl logado) {
        Comentario comentario = buscar(id);
        UsuarioLogado.exigirDonoOuGestor(logado, comentario.getUsuario().getId());

        comentario.setTexto(validarTexto(dto.texto()));

        // Texto alterado pelo autor precisa passar de novo pela moderação
        if (!UsuarioLogado.isGestor(logado)) {
            comentario.setPublico(false);
        }
        comentarioRepository.save(comentario);

        return toResponse(comentario);
    }

    public void deletar(Long id) {
        if (!comentarioRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Comentário não encontrado");
        }
        comentarioRepository.deleteById(id);
    }

    private Comentario buscar(Long id) {
        return comentarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Comentário não encontrado"));
    }

    private String validarTexto(String texto) {
        if (texto == null || texto.isBlank() || texto.length() > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O comentário deve ter de 1 a 500 caracteres");
        }
        return texto.trim();
    }

    private ComentarioResponseDto toResponse(Comentario c) {
        return new ComentarioResponseDto(
                c.getId(),
                c.getVideo().getId(),
                c.getVideo().getTitulo(),
                c.getUsuario().getId(),
                c.getUsuario().getNome(),
                c.getTexto(),
                c.getPublico(),
                c.getCriadoEm()
        );
    }
}