package com.serratec.alterdata.gitvideos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "DTO para criação ou atualização de um vídeo")
public class VideoRequestDTO {

    @NotBlank(message = "Informe o título")
    @Schema(
        description = "Título do vídeo",
        example = "Introdução ao Spring Boot",
        required = true
    )
    @Size(max = 255, message = "O título pode ter até 255 caracteres")
    private String titulo;

    @Schema(
        description = "Descrição detalhada do conteúdo do vídeo",
        example = "Neste vídeo explicamos os conceitos básicos do Spring Boot"
    )
    @Size(max = 5000, message = "A descrição pode ter até 5000 caracteres")
    private String descricao;

    @Schema(
        description = "Categoria do vídeo",
        example = "Backend"
    )
    @Size(max = 255, message = "A categoria pode ter até 255 caracteres")
    private String categoria;

    @NotBlank(message = "Informe o link do vídeo")
    @Schema(
        description = "URL do vídeo hospedado",
        example = "https://www.youtube.com/watch?v=abc123",
        required = true
    )
    @Pattern(regexp = "(?i)https?://.+", message = "Use um link http ou https")
    @Size(max = 255, message = "O link do vídeo pode ter até 255 caracteres")
    private String urlVideo;

    @Schema(
        description = "URL da imagem de thumbnail do vídeo",
        example = "https://img.youtube.com/vi/abc123/hqdefault.jpg"
    )
    @Pattern(regexp = "(?i)(https?://.+)?", message = "Use um link http ou https")
    @Size(max = 255, message = "O link da miniatura pode ter até 255 caracteres")
    private String urlThumbnail;

    @Schema(
        description = "Indica se notificações estão habilitadas para o vídeo",
        example = "true",
        defaultValue = "false"
    )
    private Boolean notificacaoHabilitada;

    // =========================
    // GETTERS E SETTERS
    // =========================

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getDescricao() {
        return descricao;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getUrlVideo() {
        return urlVideo;
    }

    public void setUrlVideo(String urlVideo) {
        this.urlVideo = urlVideo;
    }

    public String getUrlThumbnail() {
        return urlThumbnail;
    }

    public void setUrlThumbnail(String urlThumbnail) {
        this.urlThumbnail = urlThumbnail;
    }

    public Boolean getNotificacaoHabilitada() {
        return notificacaoHabilitada;
    }

    public void setNotificacaoHabilitada(Boolean notificacaoHabilitada) {
        this.notificacaoHabilitada = notificacaoHabilitada;
    }
}
