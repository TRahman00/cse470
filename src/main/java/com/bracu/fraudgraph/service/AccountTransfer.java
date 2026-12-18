package com.bracu.fraudgraph.service;

import com.bracu.fraudgraph.domain.Transaction;

/** One line on the account page: a transfer, and whether the account sent or received it. */
public record AccountTransfer(String direction, Transaction transaction) {
}