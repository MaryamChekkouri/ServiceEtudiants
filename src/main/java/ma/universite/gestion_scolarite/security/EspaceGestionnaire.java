package ma.universite.gestion_scolarite.security;

import java.text.Normalizer;
import java.util.Locale;

/** Fait le lien entre le nom d'un service et son espace (URL et autorite de securite). */
public final class EspaceGestionnaire {

    private EspaceGestionnaire() {
    }

    /** Retourne attestations, releves ou stages (ou null si le service est inconnu). */
    public static String slugDe(String nomService) {
        if (nomService == null) {
            return null;
        }
        String n = Normalizer.normalize(nomService, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
        if (n.startsWith("attestation")) {
            return "attestations";
        }
        if (n.startsWith("releve")) {
            return "releves";
        }
        if (n.startsWith("convention")) {
            return "stages";
        }
        return null;
    }

    /** Exemple : "Releve de notes" -> SERVICE_RELEVES. */
    public static String autoriteDe(String nomService) {
        String slug = slugDe(nomService);
        return slug == null ? null : "SERVICE_" + slug.toUpperCase(Locale.ROOT);
    }
}