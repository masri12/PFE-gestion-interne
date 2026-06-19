package com.pfe.projet.Reunions;

import org.springframework.stereotype.Component;

import java.util.ArrayList;

// CORRECTION : @Component est correct pour un mapper, pas @Service
@Component
public class ReunionMapper {

    public Reunion toReunion(ReunionRequest request) {
        if (request == null) {
            return null;
        }
        return Reunion.builder()
                .id(request.id())
                .titre(request.titre())
                .description(request.description())
                .date(request.date())
                .heure(request.heure())
                .lieu(request.lieu())
                .pv(request.pv())
                .documents(request.documents())
                .userIds(request.userIds() != null ? new ArrayList<>(request.userIds()) : null)
                .type(request.type())
                .clientId(request.clientId())
                .dateFin(request.dateFin())
                .heureFin(request.heureFin())
                .dureePrevue(request.dureePrevue())
                .dureeReelle(request.dureeReelle())
                .actionMiseEnPlace(request.actionMiseEnPlace())
                .descriptionAction(request.descriptionAction())
                .dateAction(request.dateAction())
                .responsableActionId(request.responsableActionId())
                .clotureAction(request.clotureAction())
                .dateCloture(request.dateCloture())
                .build();
    }

    public ReunionResponse fromReunion(Reunion reunion) {
        if (reunion == null) {
            return null;
        }
        return new ReunionResponse(
                reunion.getId(),
                reunion.getTitre(),
                reunion.getDescription(),
                reunion.getDate(),
                reunion.getHeure(),
                reunion.getLieu(),
                reunion.getPv(),
                reunion.getDocuments(),
                reunion.getUserIds(),
                reunion.getType(),
                reunion.getClientId(),
                reunion.getDateFin(),
                reunion.getHeureFin(),
                reunion.getDureePrevue(),
                reunion.getDureeReelle(),
                reunion.getActionMiseEnPlace(),
                reunion.getDescriptionAction(),
                reunion.getDateAction(),
                reunion.getResponsableActionId(),
                reunion.getClotureAction(),
                reunion.getDateCloture()
        );
    }
}