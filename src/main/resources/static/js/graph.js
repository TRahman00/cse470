
// ==================================================
// MFS FRAUDGRAPH
// F06: Interactive Transaction Network
// F07: Account-Centered Transaction Timeline
// F09: Transaction Pattern Replay
// ==================================================


// ==================================================
// F06: INTERACTIVE TRANSACTION NETWORK
// ==================================================

const cy = cytoscape({
    container: document.getElementById("transactionGraph"),

    elements: [],

    style: [
        // Default account style
        {
            selector: "node",
            style: {
                "label": "data(label)",
                "background-color": "#d8fbe6",
                "border-color": "#35bb83",
                "border-width": 3,
                "color": "#391467",
                "font-size": 13,
                "font-weight": "bold",
                "text-valign": "center",
                "text-halign": "center",
                "text-wrap": "wrap",
                "width": 85,
                "height": 85
            }
        },

        // bKash
        {
            selector: 'node[provider = "bKash"]',
            style: {
                "background-color": "#FFE1F0",
                "border-color": "#E92D85",
                "color": "#A61C60"
            }
        },

        // Nagad
        {
            selector: 'node[provider = "Nagad"]',
            style: {
                "background-color": "#FFF0DD",
                "border-color": "#F28C28",
                "color": "#A65112"
            }
        },

        // Rocket
        {
            selector: 'node[provider = "Rocket"]',
            style: {
                "background-color": "#EBDFFF",
                "border-color": "#8645C9",
                "color": "#542084"
            }
        },

        // Transaction arrows
        {
            selector: "edge",
            style: {
                "label": "data(id)",
                "width": 3,
                "line-color": "#9651d5",
                "target-arrow-color": "#9651d5",
                "target-arrow-shape": "triangle",
                "curve-style": "bezier",
                "font-size": 12,
                "color": "#542084"
            }
        },

        // Imported transactions with non-completed status are visible but subdued.
        {
            selector: 'edge[status != "Completed"]',
            style: {
                "line-style": "dashed",
                "line-color": "#aaa0b8",
                "target-arrow-color": "#aaa0b8",
                "opacity": 0.55
            }
        },

        // Selected elements
        {
            selector: ":selected",
            style: {
                "border-color": "#d62991",
                "border-width": 5,
                "line-color": "#d62991",
                "target-arrow-color": "#d62991"
            }
        },

        // F09: Previously replayed transactions
        {
            selector: "edge.replay-completed",
            style: {
                "line-color": "#35BB83",
                "target-arrow-color": "#35BB83",
                "width": 4
            }
        },

        // F09: Currently replayed transaction
        {
            selector: "edge.replay-active",
            style: {
                "line-color": "#E92D85",
                "target-arrow-color": "#E92D85",
                "width": 7,
                "z-index": 999
            }
        },

        // F09: Accounts involved in current transaction
        {
            selector: "node.replay-active",
            style: {
                "border-color": "#35BB83",
                "border-width": 7
            }
        }
    ],

    layout: {
        name: "circle",
        padding: 60
    }
});

const details = document.getElementById("graphDetails");


// ==================================================
// F06: ACCOUNT AND TRANSACTION DETAILS
// ==================================================

cy.on("tap", "node", function(event) {
    const account = event.target.data();

    details.textContent =
        "Account: " + account.id +
        " | Provider: " + account.provider;

    // Update the F07 timeline
    showAccountTimeline(account.id);
    showConnectedAccounts(account.id);
});

cy.on("tap", "edge", function(event) {
    const transaction = event.target.data();

    details.textContent =
        "Transaction: " + transaction.id +
        " | From: " + transaction.source +
        " | To: " + transaction.target +
        " | Amount: Tk " + transaction.amount +
        " | Time: " + transaction.time;
});


// ==================================================
// F07: ACCOUNT-CENTERED TRANSACTION TIMELINE
// ==================================================

function showAccountTimeline(accountId) {
    const timeline = document.getElementById("accountTimeline");
    const subtitle = document.getElementById("timelineSubtitle");

    const account = cy.getElementById(accountId).data();

    subtitle.textContent =
        "Transaction history for Account " + accountId +
        " (" + account.provider + ")";

    // Find incoming and outgoing transactions
    const transactions = [];

    cy.edges().forEach(function(edge) {
        const transaction = edge.data();

        if (
            transaction.source === accountId ||
            transaction.target === accountId
        ) {
            transactions.push(transaction);
        }
    });

    // Sort by time and use transaction ID to break ties
    transactions.sort(function(a, b) {
        const timeComparison = a.time.localeCompare(b.time);

        return timeComparison !== 0
            ? timeComparison
            : a.id.localeCompare(b.id);
    });

    // Remove previous timeline entries
    timeline.replaceChildren();

    // Empty account history
    if (transactions.length === 0) {
        const empty = document.createElement("p");

        empty.className = "timeline-empty";
        empty.textContent =
            "No transactions found for this account.";

        timeline.appendChild(empty);
        return;
    }

    // Create transaction cards
    transactions.forEach(function(transaction) {
        const outgoing = transaction.source === accountId;

        const direction = outgoing
            ? "Outgoing"
            : "Incoming";

        const otherAccountId = outgoing
            ? transaction.target
            : transaction.source;

        const otherAccount = cy.getElementById(otherAccountId);
        const otherProvider = otherAccount.data("provider");

        const entry = document.createElement("div");
        entry.className = "timeline-entry";

        // Apply transaction direction styling
        if (outgoing) {
            entry.classList.add("timeline-outgoing");
        } else {
            entry.classList.add("timeline-incoming");
        }

        const heading = document.createElement("strong");

        heading.textContent =
            transaction.time + " | " +
            transaction.id + " | " +
            direction;

        const description = document.createElement("p");

        description.textContent =
            "Account " + transaction.source +
            " → Account " + transaction.target +
            " | Tk " +
            transaction.amount.toLocaleString("en-BD") +
            " | Connected account: " +
            otherAccountId +
            " (" + otherProvider + ")";

        entry.appendChild(heading);
        entry.appendChild(description);

        timeline.appendChild(entry);
    });
}


// ==================================================
// F09: TRANSACTION PATTERN REPLAY
// ==================================================

// Predefined sequences for the current simulated dataset
const replaySequences = { cycle: [], all: [] };

// Replay interface elements
const replayPattern = document.getElementById("replayPattern");
const replayPrevious = document.getElementById("replayPrevious");
const replayPlay = document.getElementById("replayPlay");
const replayPause = document.getElementById("replayPause");
const replayNext = document.getElementById("replayNext");
const replayReset = document.getElementById("replayReset");

const replayProgress = document.getElementById("replayProgress");
const replayDetails = document.getElementById("replayDetails");

// -1 means no transaction has been replayed yet
let replayIndex = -1;

// Timer used for automatic playback
let replayTimer = null;


// Get the transactions belonging to the selected sequence
function getReplayEdges() {
    const transactionIds =
        replaySequences[replayPattern.value] || [];

    const edges = [];

    transactionIds.forEach(function(id) {
        const edge = cy.getElementById(id);

        if (edge.length > 0) {
            edges.push(edge);
        }
    });

    return edges;
}


// Stop automatic playback
function stopReplayTimer() {
    if (replayTimer !== null) {
        clearInterval(replayTimer);
        replayTimer = null;
    }
}


// Update graph highlights and replay information
function updateReplayDisplay() {
    const edges = getReplayEdges();
    const total = edges.length;

    // Clear previous replay highlighting
    cy.elements().removeClass(
        "replay-active replay-completed"
    );

    // Highlight transactions completed before the current step
    for (let i = 0; i < replayIndex; i++) {
        edges[i].addClass("replay-completed");
    }

    // Highlight the current transaction and its accounts
    if (replayIndex >= 0 && replayIndex < total) {
        const activeEdge = edges[replayIndex];
        const transaction = activeEdge.data();

        activeEdge.addClass("replay-active");

        cy.getElementById(transaction.source)
            .addClass("replay-active");

        cy.getElementById(transaction.target)
            .addClass("replay-active");

        replayProgress.textContent =
            "Step " + (replayIndex + 1) +
            " of " + total;

        replayDetails.textContent =
            transaction.time +
            " | " + transaction.id +
            " | Account " + transaction.source +
            " → Account " + transaction.target +
            " | Tk " +
            transaction.amount.toLocaleString("en-BD");

    } else {
        replayProgress.textContent =
            "Step 0 of " + total;

        replayDetails.textContent =
            "Select Play or Next to begin the replay.";
    }

    // Enable or disable controls depending on replay state
    const playing = replayTimer !== null;

    replayPrevious.disabled =
        playing || replayIndex < 0;

    replayPlay.disabled =
        playing || total === 0;

    replayPause.disabled =
        !playing;

    replayNext.disabled =
        playing || replayIndex >= total - 1;

    replayReset.disabled =
        !playing && replayIndex < 0;
}


// Move forward by one transaction
function advanceReplay() {
    const edges = getReplayEdges();

    if (replayIndex >= edges.length - 1) {
        stopReplayTimer();
        updateReplayDisplay();
        return;
    }

    replayIndex++;

    if (replayIndex >= edges.length - 1) {
        stopReplayTimer();
    }

    updateReplayDisplay();
}


// PLAY: Automatically replay transactions
replayPlay.addEventListener("click", function() {
    const edges = getReplayEdges();

    if (edges.length === 0 || replayTimer !== null) {
        return;
    }

    // Restart from the beginning if replay already finished
    if (replayIndex >= edges.length - 1) {
        replayIndex = -1;
    }

    // Show the first or next step immediately
    advanceReplay();

    // Automatically advance through remaining transactions
    if (replayIndex < edges.length - 1) {
        replayTimer = setInterval(function() {
            advanceReplay();
        }, 1500);
    }

    updateReplayDisplay();
});


// PAUSE: Stop automatic playback without resetting progress
replayPause.addEventListener("click", function() {
    stopReplayTimer();
    updateReplayDisplay();
});


// NEXT: Move to the next transaction
replayNext.addEventListener("click", function() {
    stopReplayTimer();
    advanceReplay();
});


// PREVIOUS: Move back one step
replayPrevious.addEventListener("click", function() {
    stopReplayTimer();

    if (replayIndex >= 0) {
        replayIndex--;
    }

    updateReplayDisplay();
});


// RESET: Return to the beginning
replayReset.addEventListener("click", function() {
    stopReplayTimer();

    replayIndex = -1;

    updateReplayDisplay();
});


// Changing sequences resets the replay
replayPattern.addEventListener("change", function() {
    stopReplayTimer();

    replayIndex = -1;

    updateReplayDisplay();
});


// Initialize the replay interface
updateReplayDisplay();


// ==================================================
// F08: CONNECTED ACCOUNTS EXPLORATION
// ==================================================

function showConnectedAccounts(accountId) {
    const container = document.getElementById("connectedAccounts");
    const subtitle = document.getElementById("connectedSubtitle");

    if (!container || !subtitle) {
        return;
    }

    const connections = new Map();

    // Find transactions involving the selected account
    cy.edges().forEach(function(edge) {
        const transaction = edge.data();

        const outgoing = transaction.source === accountId;
        const incoming = transaction.target === accountId;

        if (!outgoing && !incoming) {
            return;
        }

        const otherId = outgoing
            ? transaction.target
            : transaction.source;

        if (!connections.has(otherId)) {
            connections.set(otherId, {
                incoming: 0,
                outgoing: 0,
                transactions: []
            });
        }

        const connection = connections.get(otherId);

        if (outgoing) {
            connection.outgoing++;
        } else {
            connection.incoming++;
        }

        connection.transactions.push({
            id: transaction.id,
            time: transaction.time,
            amount: transaction.amount,
            direction: outgoing ? "Outgoing" : "Incoming"
        });
    });

    // Clear previous account information
    container.replaceChildren();

    subtitle.textContent =
        "Account " + accountId + " has " +
        connections.size + " directly connected account(s).";

    if (connections.size === 0) {
        const empty = document.createElement("p");
        empty.className = "timeline-empty";
        empty.textContent = "No connected accounts found.";
        container.appendChild(empty);
        return;
    }

    // Display connected accounts in alphabetical order
    const sortedConnections = Array.from(connections.entries())
        .sort(function(a, b) {
            return a[0].localeCompare(b[0]);
        });

    sortedConnections.forEach(function([otherId, connection]) {
        const otherAccount = cy.getElementById(otherId).data();

        const card = document.createElement("div");
        card.className = "timeline-entry";
        card.style.marginBottom = "12px";

// Allow investigators to explore a connected account
card.style.cursor = "pointer";
card.tabIndex = 0;
card.setAttribute("role", "button");
card.setAttribute(
    "aria-label",
    "Explore connected account " + otherId
);

function openConnectedAccount() {
    const selectedAccount = cy.getElementById(otherId);

    cy.elements().unselect();
    selectedAccount.select();

    details.textContent =
        "Account: " + otherId +
        " | Provider: " + otherAccount.provider;

    showAccountTimeline(otherId);
    showConnectedAccounts(otherId);
}

card.addEventListener("click", openConnectedAccount);

card.addEventListener("keydown", function(event) {
    if (event.key === "Enter" || event.key === " ") {
        event.preventDefault();
        openConnectedAccount();
    }
});


        const heading = document.createElement("strong");
        heading.textContent =
            "Account " + otherId +
            " (" + otherAccount.provider + ")";

        const summary = document.createElement("p");
        summary.textContent =
            "Incoming: " + connection.incoming +
            " | Outgoing: " + connection.outgoing +
            " | Total transactions: " +
            connection.transactions.length;

        card.appendChild(heading);
        card.appendChild(summary);

        connection.transactions.sort(function(a, b) {
            return a.time.localeCompare(b.time) ||
                   a.id.localeCompare(b.id);
        });

        connection.transactions.forEach(function(transaction) {
            const item = document.createElement("p");

            item.textContent =
                transaction.time +
                " | " + transaction.id +
                " | " + transaction.direction +
                " | Tk " +
                transaction.amount.toLocaleString("en-BD");

            item.style.marginTop = "8px";

            card.appendChild(item);
        });

        container.appendChild(card);
    });
}

// GRAPH_CSV_INTEGRATION_V1
// Graph, account timeline, connected accounts, and replay all consume the same
// latest MongoDB dataset that the F11-F15 detectors read. No hard-coded edges.
async function loadLatestCsvGraph() {
    const info = document.getElementById("datasetSummary");
    try {
        const response = await fetch("/api/graph/latest", {
            credentials: "same-origin",
            headers: { "Accept": "application/json" }
        });
        if (!response.ok) {
            throw new Error("Graph API returned HTTP " + response.status);
        }
        const dataset = await response.json();
        if (!Array.isArray(dataset.nodes) || !Array.isArray(dataset.transactions)) {
            throw new Error("Graph API response is incomplete");
        }

        stopReplayTimer();
        replayIndex = -1;
        cy.elements().remove();
        cy.add(dataset.nodes.map(node => ({ data: node })));
        cy.add(dataset.transactions.map(transaction => ({ data: transaction })));
        cy.layout({ name: "cose", animate: false, padding: 60, randomize: false }).run();

        replaySequences.cycle = Array.isArray(dataset.cycleIds) ? dataset.cycleIds : [];
        replaySequences.all = dataset.transactions.map(t => t.id);
        if (replayPattern.value === "cycle" && replaySequences.cycle.length === 0) {
            replayPattern.value = "all";
        }
        updateReplayDisplay();
        details.textContent = "Select a graph node or arrow to inspect its imported transaction evidence.";
        const completed = dataset.transactions.filter(t => t.status === "Completed").length;
        info.textContent = "Imported CSV: " + dataset.fileName + " (" +
            dataset.transactions.length + " transactions; " + completed + " completed).";
    } catch (error) {
        info.textContent = "Graph dataset could not be loaded. Import a CSV at /imports, then refresh.";
        details.textContent = "Graph loading error: " + error.message;
        console.error("Graph CSV integration:", error);
    }
}
loadLatestCsvGraph();