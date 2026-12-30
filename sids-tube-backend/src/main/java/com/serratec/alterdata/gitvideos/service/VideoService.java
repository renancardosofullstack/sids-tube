package com.serratec.alterdata.gitvideos.service;

import com.serratec.alterdata.gitvideos.dto.VideoRequestDTO;
import com.serratec.alterdata.gitvideos.dto.VideoResponseDTO;
import com.serratec.alterdata.gitvideos.enums.Role;
import com.serratec.alterdata.gitvideos.model.Usuario;
import com.serratec.alterdata.gitvideos.model.Video;
import com.serratec.alterdata.gitvideos.repository.ComentarioRepository;
import com.serratec.alterdata.gitvideos.repository.CurtidaRepository;
import com.serratec.alterdata.gitvideos.repository.VisualizacaoRepository;
import com.serratec.alterdata.gitvideos.repository.UsuarioRepository;
import com.serratec.alterdata.gitvideos.repository.VideoRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class VideoService {

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ComentarioRepository comentarioRepository;

    @Autowired
    private CurtidaRepository curtidaRepository;

    @Autowired
    private VisualizacaoRepository visualizacaoRepository;

    @Autowired
    private EmailService emailService;

    public List<VideoResponseDTO> listarTodos() {
        return videoRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public VideoResponseDTO buscarPorId(Long id) {
        return videoRepository.findById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vídeo não encontrado"));
    }

    public VideoResponseDTO criar(VideoRequestDTO dto) {
        Video video = new Video();
        aplicarDTO(video, dto);

        Video videoSalvo = videoRepository.save(video);

        if (Boolean.TRUE.equals(videoSalvo.getNotificacaoHabilitada())) {
            List<Usuario> alunos = usuarioRepository.findByRole(Role.ALUNO);

            for (Usuario aluno : alunos) {
                try {
                    emailService.enviarNotificacaoNovoVideo(
                            aluno.getEmail(),
                            videoSalvo.getTitulo()
                    );
                } catch (Exception e) {
                    System.err.println("Falha ao enviar e-mail para: " + aluno.getEmail());
                    e.printStackTrace();
                }
            }
        }

        return toResponse(videoSalvo);
    }

    public VideoResponseDTO atualizar(Long id, VideoRequestDTO dto) {
        Video video = videoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Vídeo não encontrado"));

        aplicarDTO(video, dto);
        return toResponse(videoRepository.save(video));
    }

    @Transactional
    public void deletar(Long id) {
        if (!videoRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vídeo não encontrado");
        }

        // Sem isto o banco recusa excluir vídeos que já têm interações
        comentarioRepository.deleteByVideoId(id);
        curtidaRepository.deleteByVideoId(id);
        visualizacaoRepository.deleteByVideoId(id);

        videoRepository.deleteById(id);
    }

    private void aplicarDTO(Video video, VideoRequestDTO dto) {
        video.setTitulo(dto.getTitulo());
        video.setDescricao(dto.getDescricao());
        video.setCategoria(dto.getCategoria());
        video.setUrlVideo(dto.getUrlVideo());
        video.setUrlThumbnail(dto.getUrlThumbnail());
        video.setNotificacaoHabilitada(dto.getNotificacaoHabilitada());
    }

    private VideoResponseDTO toResponse(Video video) {
        return new VideoResponseDTO(
                video.getId(),
                video.getTitulo(),
                video.getDescricao(),
                video.getCategoria(),
                video.getUrlVideo(),
                video.getUrlThumbnail(),
                video.getNotificacaoHabilitada(),
                video.getDataEnvio()
        );
    }
}