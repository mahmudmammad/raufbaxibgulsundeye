package az.legalqa.features.retrieval;

import az.legalqa.features.corpus.Article;

public record CandidateArticle(Article article, double score) {}
