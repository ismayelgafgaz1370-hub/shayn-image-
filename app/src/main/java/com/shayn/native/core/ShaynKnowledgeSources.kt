package com.shayn.app.core

data class KnowledgeSource(val name: String, val category: String, val url: String, val priority: Int)

object ShaynKnowledgeSources {
    val sources = listOf(
        KnowledgeSource("OpenAlex","پژوهش و مقالات","https://api.openalex.org",100),
        KnowledgeSource("Crossref","DOI و فراداده علمی","https://api.crossref.org",100),
        KnowledgeSource("Semantic Scholar","مقالات و استنادها","https://api.semanticscholar.org",95),
        KnowledgeSource("PubMed","پزشکی و زیست‌پزشکی","https://pubmed.ncbi.nlm.nih.gov",100),
        KnowledgeSource("Europe PMC","پزشکی و متن علمی","https://europepmc.org",100),
        KnowledgeSource("arXiv","پیش‌چاپ‌های علمی","https://arxiv.org",90),
        KnowledgeSource("OpenCitations","شبکه استنادها","https://opencitations.net",90),
        KnowledgeSource("Wikidata","دانش ساختاریافته","https://www.wikidata.org",85),
        KnowledgeSource("ORCID","پژوهشگران","https://orcid.org",85),
        KnowledgeSource("ROR","سازمان‌ها و مؤسسات پژوهشی","https://ror.org",80),
        KnowledgeSource("DOAJ","مجلات دسترسی آزاد","https://doaj.org",85),
        KnowledgeSource("Unpaywall","مقالات دسترسی آزاد","https://unpaywall.org",85),
        KnowledgeSource("DataCite","داده و پژوهش","https://datacite.org",85),
        KnowledgeSource("OpenAIRE","پژوهش و داده باز","https://www.openaire.eu",85),
        KnowledgeSource("Zenodo","داده، کد و پژوهش","https://zenodo.org",80),
        KnowledgeSource("NASA","فضا و نجوم","https://www.nasa.gov",100),
        KnowledgeSource("NOAA","آب‌وهوا و اقلیم","https://www.noaa.gov",100),
        KnowledgeSource("USGS","زمین‌شناسی و زمین","https://www.usgs.gov",100),
        KnowledgeSource("NIST","اندازه‌گیری و علوم فیزیکی","https://www.nist.gov",100),
        KnowledgeSource("WHO","سلامت و پزشکی","https://www.who.int",100),
        KnowledgeSource("CDC","سلامت عمومی","https://www.cdc.gov",95),
        KnowledgeSource("NIH","پژوهش پزشکی","https://www.nih.gov",100),
        KnowledgeSource("UN","آمار و اطلاعات بین‌المللی","https://www.un.org",90),
        KnowledgeSource("World Bank","اقتصاد و توسعه","https://www.worldbank.org",90),
        KnowledgeSource("IMF","اقتصاد و مالیه","https://www.imf.org",90),
        KnowledgeSource("OECD","اقتصاد و سیاست عمومی","https://www.oecd.org",90),
        KnowledgeSource("Eurostat","آمار اروپا","https://ec.europa.eu/eurostat",90),
        KnowledgeSource("Wikimedia","دانش عمومی","https://www.wikimedia.org",75)
    )

    fun forPrompt(): String = sources.sortedByDescending { it.priority }.joinToString("\n") {
        "- ${it.name} | ${it.category} | ${it.url}"
    }
}