-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Hôte : 127.0.0.1
-- Généré le : ven. 27 nov. 2026 à 13:02
-- Version du serveur : 10.4.32-MariaDB
-- Version de PHP : 8.2.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Base de données : `reservationdb`
--

-- --------------------------------------------------------

--
-- Structure de la table `reservation`
--

CREATE TABLE `reservation` (
  `id` int(11) NOT NULL,
  `idUtilisateur` int(11) NOT NULL,
  `idSalle` int(11) NOT NULL,
  `date` date NOT NULL,
  `heureDebut` time NOT NULL,
  `heureFin` time NOT NULL,
  `motif` varchar(255) NOT NULL,
  `statut` varchar(10) NOT NULL DEFAULT 'CONFIRMEE'
) ;

--
-- Déchargement des données de la table `reservation`
--

INSERT INTO `reservation` (`id`, `idUtilisateur`, `idSalle`, `date`, `heureDebut`, `heureFin`, `motif`, `statut`) VALUES
(1, 2, 1, '2026-11-28', '09:00:00', '11:00:00', 'Cours de Java avancee', 'ANNULEE'),
(2, 3, 4, '2026-11-28', '14:00:00', '16:00:00', 'Travaux pratiques JDBC', 'CONFIRMEE'),
(3, 2, 6, '2026-11-29', '10:00:00', '11:30:00', 'Reunion de projet', 'ANNULEE'),
(4, 2, 2, '2026-11-28', '09:00:00', '10:00:00', 'Club', 'CONFIRMEE'),
(5, 1, 3, '2026-11-28', '09:00:00', '10:00:00', 'Forum', 'CONFIRMEE'),
(6, 3, 2, '2026-11-28', '10:00:00', '11:30:00', 'DS', 'CONFIRMEE');

--
-- Déclencheurs `reservation`
--
DELIMITER $$
CREATE TRIGGER `trg_reservation_chevauchement_insert` BEFORE INSERT ON `reservation` FOR EACH ROW BEGIN
    IF NEW.statut = 'CONFIRMEE' AND EXISTS (
        SELECT 1 FROM Reservation r
        WHERE r.idSalle = NEW.idSalle
          AND r.`date` = NEW.`date`
          AND r.statut = 'CONFIRMEE'
          AND r.heureDebut < NEW.heureFin
          AND r.heureFin > NEW.heureDebut
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Salle indisponible sur ce creneau';
    END IF;
END
$$
DELIMITER ;
DELIMITER $$
CREATE TRIGGER `trg_reservation_chevauchement_update` BEFORE UPDATE ON `reservation` FOR EACH ROW BEGIN
    IF NEW.statut = 'CONFIRMEE' AND EXISTS (
        SELECT 1 FROM Reservation r
        WHERE r.id <> NEW.id
          AND r.idSalle = NEW.idSalle
          AND r.`date` = NEW.`date`
          AND r.statut = 'CONFIRMEE'
          AND r.heureDebut < NEW.heureFin
          AND r.heureFin > NEW.heureDebut
    ) THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Salle indisponible sur ce creneau';
    END IF;
END
$$
DELIMITER ;

-- --------------------------------------------------------

--
-- Structure de la table `salle`
--

CREATE TABLE `salle` (
  `id` int(11) NOT NULL,
  `nom` varchar(100) NOT NULL,
  `type` varchar(30) NOT NULL,
  `capacite` int(11) NOT NULL,
  `disponible` tinyint(1) NOT NULL DEFAULT 1
) ;

--
-- Déchargement des données de la table `salle`
--

INSERT INTO `salle` (`id`, `nom`, `type`, `capacite`, `disponible`) VALUES
(1, 'Salle 1', 'COURS', 40, 1),
(2, 'Salle 2', 'TD', 35, 1),
(3, 'Amphi A', 'AMPHI', 200, 1),
(4, 'Atelier 5', 'ATELIER', 30, 1),
(5, 'Atelier 4', 'ATELIER', 25, 1),
(6, 'Amphi B', 'AMPHI', 12, 1),
(7, 'Atelier TP', 'TP', 30, 0);

-- --------------------------------------------------------

--
-- Structure de la table `utilisateur`
--

CREATE TABLE `utilisateur` (
  `id` int(11) NOT NULL,
  `nom` varchar(100) NOT NULL,
  `email` varchar(150) NOT NULL,
  `motDePasse` char(64) NOT NULL,
  `role` varchar(10) NOT NULL DEFAULT 'USER'
) ;

--
-- Déchargement des données de la table `utilisateur`
--

INSERT INTO `utilisateur` (`id`, `nom`, `email`, `motDePasse`, `role`) VALUES
(1, 'Administrateur', 'admin@ensa.ma', 'a36aef5a11c4073fbe60314fc9df530a9d5f986533594d1f5190742ff9e0e408', 'ADMIN'),
(2, 'Amira', 'amira@ensa.ma', '03a808b48803aa868655836172232de9711c35120133ea2bf2ab3bd26aef893f', 'USER'),
(3, 'Salma', 'salma@ensa.ma', '8a25c5991b32bf99e38409987d87b68b260ca8e83facc9249d79a388fc460444', 'USER');

--
-- Index pour les tables déchargées
--

--
-- Index pour la table `reservation`
--
ALTER TABLE `reservation`
  ADD PRIMARY KEY (`id`),
  ADD KEY `fk_reservation_utilisateur` (`idUtilisateur`),
  ADD KEY `idx_reservation_creneau` (`idSalle`,`date`,`statut`);

--
-- Index pour la table `salle`
--
ALTER TABLE `salle`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uq_salle_nom` (`nom`);

--
-- Index pour la table `utilisateur`
--
ALTER TABLE `utilisateur`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uq_utilisateur_email` (`email`);

--
-- AUTO_INCREMENT pour les tables déchargées
--

--
-- AUTO_INCREMENT pour la table `reservation`
--
ALTER TABLE `reservation`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT pour la table `salle`
--
ALTER TABLE `salle`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT pour la table `utilisateur`
--
ALTER TABLE `utilisateur`
  MODIFY `id` int(11) NOT NULL AUTO_INCREMENT;

--
-- Contraintes pour les tables déchargées
--

--
-- Contraintes pour la table `reservation`
--
ALTER TABLE `reservation`
  ADD CONSTRAINT `fk_reservation_salle` FOREIGN KEY (`idSalle`) REFERENCES `salle` (`id`),
  ADD CONSTRAINT `fk_reservation_utilisateur` FOREIGN KEY (`idUtilisateur`) REFERENCES `utilisateur` (`id`);
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
