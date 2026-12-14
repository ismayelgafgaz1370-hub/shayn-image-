package com.shayn.app.core

/**
 * Local scientific-domain map for reasoning. This is a taxonomy and method registry,
 * not a dump of copyrighted books or papers.
 */
object ScientificKnowledgeDomains {
    val reasoning = listOf(
        "deductive","inductive","abductive","Bayesian","causal","decision","game-theoretic",
        "epistemic","scientific","non-monotonic","default reasoning","analogical","temporal",
        "spatial","probabilistic","uncertainty","argumentation","counterfactual",
        "model-based reasoning","case-based reasoning","planning","means-ends analysis",
        "self-ask","ReAct","reflection","verification","automated theorem proving",
        "first-order logic","higher-order logic","modal logic","temporal logic",
        "description logic","intuitionistic logic","paraconsistent logic"
    )
    val constraints = listOf(
        "constraint satisfaction","constraint programming","constraint propagation",
        "node consistency","arc consistency","path consistency","generalized arc consistency",
        "backtracking","forward checking","variable ordering","domain filtering",
        "SAT","MaxSAT","Weighted MaxSAT","SMT","CP","CP-SAT","ILP","MILP",
        "answer set programming","constraint logic programming","hard constraints",
        "soft constraints","weighted constraints","temporal constraints",
        "resource constraints","scheduling","planning under constraints",
        "conflict detection","unsatisfiable-core analysis","constraint relaxation",
        "constraint optimization","multi-objective optimization"
    )
    val mathematics = listOf(
        "arithmetic","algebra","linear algebra","abstract algebra","group theory",
        "ring theory","field theory","number theory","combinatorics","graph theory",
        "geometry","analytic geometry","differential geometry","topology",
        "real analysis","complex analysis","functional analysis","measure theory",
        "calculus","differential equations","partial differential equations",
        "numerical analysis","optimization","convex optimization","linear programming",
        "probability","statistics","stochastic processes","information theory",
        "category theory","mathematical logic","set theory","model theory",
        "proof theory","computability theory","complexity theory","game theory",
        "dynamical systems","chaos theory","mathematical modeling"
    )
    val quantum = listOf(
        "quantum mechanics","quantum information","qubits","superposition","measurement",
        "quantum states","density matrices","Hilbert spaces","unitary operators",
        "Hermitian operators","tensor products","entanglement","Bell inequalities",
        "quantum channels","quantum circuits","quantum gates","quantum algorithms",
        "Deutsch-Jozsa","Bernstein-Vazirani","Simon","Grover","Shor",
        "quantum Fourier transform","phase estimation","amplitude amplification",
        "Hamiltonian simulation","quantum walks","variational quantum algorithms",
        "VQE","QAOA","quantum optimization","quantum machine learning",
        "quantum error correction","stabilizer codes","surface codes",
        "fault-tolerant quantum computing","NISQ","quantum complexity",
        "BQP","quantum cryptography","BB84","quantum teleportation",
        "superdense coding","quantum tomography","quantum simulation",
        "quantum chemistry","quantum many-body physics","quantum field theory"
    )

    fun promptSection(): String = buildString {
        appendLine("دانش محلی تخصصی شاین:")
        appendLine("استدلال: " + reasoning.joinToString(", "))
        appendLine("قیود: " + constraints.joinToString(", "))
        appendLine("ریاضیات: " + mathematics.joinToString(", "))
        appendLine("کوانتوم: " + quantum.joinToString(", "))
        appendLine("قاعده: از این فهرست برای انتخاب روش حل استفاده کن؛ وجود نام یک حوزه به معنی داشتن منبع کامل آن حوزه نیست.")
    }
}