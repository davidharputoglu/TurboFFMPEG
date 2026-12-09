#!/usr/bin/env python3
# -*- coding: utf-8 -*-
from setuptools import setup, find_packages

setup(
    name="TurboFFMPEG",
    version="1.0.0",
    description="Suite graphique moderne pour FFmpeg (conversion, sous-titres, outils)",
    author="David HARPUTOGLU",
    author_email="kasparof57@gmail.com",
    url="https://github.com/kasparof57/TurboFFMPEG",
    license="GPL-3.0-only",
    packages=find_packages(),
    include_package_data=True,
    python_requires=">=3.7",
    install_requires=[
        "PyQt6>=6.5; python_version>='3.8'",
        "PyQt5>=5.15; python_version<'3.8'",
    ],
    entry_points={"gui_scripts": ["TurboFFMPEG=main:main"]},
    classifiers=[
        "Development Status :: 4 - Beta",
        "Environment :: X11 Applications :: Qt",
        "Intended Audience :: End Users/Desktop",
        "License :: OSI Approved :: GNU General Public License v3 (GPLv3)",
        "Operating System :: OS Independent",
        "Programming Language :: Python :: 3",
        "Topic :: Multimedia :: Video",
        "Topic :: Multimedia :: Sound/Audio",
    ],
)
