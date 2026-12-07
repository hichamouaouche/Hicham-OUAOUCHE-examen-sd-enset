#!/usr/bin/env python3
"""Génère un RIB marocain valide (24 chiffres, clé modulo 97) à partir de 22 chiffres.
Usage : rib.py [22 chiffres]      -> affiche le RIB complet
Pour les virements, les 6 derniers chiffres du compte (positions 17-22) donnent le solde simulé /10.
  ex : rib.py 0077800000000000050000 -> compte avec 5 000,00 DH simulés"""
import sys

def with_key(first22: str) -> str:
    assert len(first22) == 22 and first22.isdigit(), "22 chiffres attendus"
    return first22 + "%02d" % (97 - (int(first22) * 100) % 97)

if __name__ == "__main__":
    print(with_key(sys.argv[1] if len(sys.argv) > 1 else "0077800000000000012345"))
