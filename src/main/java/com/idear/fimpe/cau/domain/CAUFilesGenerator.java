package com.idear.fimpe.cau.domain;

import com.idear.fimpe.cau.infraestructure.CAUFilesGeneratorXMLException;
import com.idear.fimpe.enums.PrefixFile;

import java.nio.file.Path;

public interface CAUFilesGenerator {

    void generateFiles(CAUNumberControl CAUNumberControl, PrefixFile prefixFile) throws CAUFilesGeneratorXMLException;

    Path getNumberControlFile();

    Path getDataFile();
}
