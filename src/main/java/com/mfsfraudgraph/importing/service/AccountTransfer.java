package com.mfsfraudgraph.importing.service;

import com.mfsfraudgraph.importing.domain.Transaction;

/** One line on the account page: a transfer, and whether the account sent or received it. */
public record AccountTransfer(String direction, Transaction transaction) {
}