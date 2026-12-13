package tn.hide.orientation.engagement;

public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(WishlistStatus from, WishlistStatus to) {
        super(to == null
                ? "Le statut demandé est invalide."
                : "Transition de statut non autorisée : de " + from.getLabel() + " vers " + to.getLabel() + ".");
    }
}
