package com.fdmgroup.elevator.views;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.GraphicsEnvironment;
import java.awt.MouseInfo;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Arrays;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.fdmgroup.elevator.enums.QueueType;
import com.fdmgroup.elevator.models.Elevator;
import com.fdmgroup.elevator.messaging.Messages;

/**
 * Swing view for rendering elevator positions and status information.
 */
public class FrameView implements Runnable {
	private static final Logger LOGGER = LogManager.getLogger(FrameView.class);
	private static final int FRAME_WIDTH = 1080;
	private static final int FRAME_HEIGHT = 1050;

	private final int LEFT_OFFSET = 10;
	private final int LABEL_OFFSET = 20;
	private final int FONT_SIZE = 14;
	private int gHeight = 34; // Height of section below of floors
	private int liftWidth; // The lift width
	private int leftOffset = 50; // left offset for floors
	private final int maxFloor; // Maximum number of floors
	private final int minFloor; // Minimum number of floors
	private final int numLift;
	private int spacer; // Gap between elevators
	private JFrame jframe; // Frame for the graphics
	private final Point liftPoint; // Point for the lift location
	private final String titleName;
	private final Runnable onCloseRequest;

	private final Timer timer; // Timer to draw the graphics
	private Dimension liftDimension; // The lift dimensions

	private Dimension levelLabelDimension; // Label dimensions
	private FontMetrics fm; // Font metrics for font used in graphics
	private final Messages messages; // Contains messaging services
	private final int[] floors; // Current floor location
	private final int[] state; // Current elevator states
	private final int[] people; // People in each elevator

	private final String[] info; // General information

	/**
	 * Creates a frame view without a close callback.
	 *
	 * @param titleName window title
	 * @param minFloor minimum floor
	 * @param maxFloor maximum floor
	 * @param numLift number of elevators
	 * @param messages shared message bus
	 */
	public FrameView(String titleName, final int minFloor, final int maxFloor, final int numLift, Messages messages) {
		this(titleName, minFloor, maxFloor, numLift, messages, null);
	}

	/**
	 * Creates a frame view.
	 *
	 * @param titleName window title
	 * @param minFloor minimum floor
	 * @param maxFloor maximum floor
	 * @param numLift number of elevators
	 * @param messages shared message bus
	 * @param onCloseRequest callback invoked when the window requests shutdown
	 */
	public FrameView(String titleName, final int minFloor, final int maxFloor, final int numLift, Messages messages,
			Runnable onCloseRequest) {
		this.titleName = titleName;
		this.minFloor = minFloor;
		this.maxFloor = maxFloor;
		this.numLift = numLift;
		this.messages = messages;
		this.onCloseRequest = onCloseRequest;

		levelLabelDimension = new Dimension();
		liftPoint = new Point();

		timer = new Timer(250, null); // Timer for repaints

		// Initialise arrays for display values
		floors = new int[numLift];
		state = new int[numLift];
		Arrays.fill(state, 2);

		people = new int[numLift]; // default to 0

		info = new String[numLift];
	}

	/**
	 * Starts the Swing UI when graphics are available.
	 */
	@Override
	public void run() {
		if (GraphicsEnvironment.isHeadless()) {
			LOGGER.info("Headless environment detected. GUI will not be started.");
			return;
		}
		SwingUtilities.invokeLater(this::startGraphics);
	}

	private void startGraphics() {
		if (jframe != null) {
			return;
		}

		jframe = new JFrame(titleName);
		jframe.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
		jframe.setSize(FRAME_WIDTH, FRAME_HEIGHT);
		jframe.addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent e) {
				if (onCloseRequest != null) {
					onCloseRequest.run();
				} else {
					close();
				}
			}
		});

		jframe.add(new JComponent() {
			private static final long serialVersionUID = 1L;
			{

					timer.addActionListener((ActionEvent e) -> repaint());
					timer.start();
				}

			@Override
			public void paintComponent(Graphics graphics) {
				super.paintComponent(graphics);
				int levelHeight = (getHeight() - gHeight) / (maxFloor);
					String message;

				setFont(new Font("Arial", Font.BOLD, FONT_SIZE));
				fm = graphics.getFontMetrics(this.getFont());
				liftWidth = 40;

				levelHeight = (getHeight() - gHeight - leftOffset) / (maxFloor);

				drawBackgroundGrid(graphics, getHeight(), getWidth());

				// ELEVATORS
				liftDimension = new Dimension(liftWidth, levelHeight);
				spacer = (int) (getWidth() - (2 * leftOffset) - numLift * liftDimension.width) / (numLift + 1);

				while (spacer < 10) // REDUCE LIFT DIMENSIONS SPACING < MIN SPACING
				{
					liftWidth--;
					liftDimension.width--;
					spacer = (int) (getWidth() - (2 * leftOffset) - numLift * liftDimension.width) / (numLift + 1);
				}

				for (int i = 0; i < numLift; i++) // Draw elevators
				{
					if ((message = messages.getMessage(QueueType.OUTPUT, i + 1, 'F', true)) != null)
						floors[i] = Integer.parseInt(message);

						if ((message = messages.getMessage(QueueType.OUTPUT, i + 1, 'C', true)) != null)
							if (message.length() > 0) {
								// Command messages are consumed to keep the queue fresh even though the
								// current view renders only floor, people, direction, and state.
							}

						if ((message = messages.getMessage(QueueType.OUTPUT, i + 1, 'P', true)) != null) {
							people[i] = Integer.parseInt(message);
						}

					if ((message = messages.getMessage(QueueType.OUTPUT, i + 1, 'I', true)) != null)
						info[i] = message;

					liftPoint.x = leftOffset + spacer + i * (spacer + liftDimension.width);
					liftPoint.y = (getHeight() - liftDimension.height - gHeight)
							- ((floors[i] - minFloor) * (levelHeight));
					drawValueToSide("" + floors[i], graphics); // current floor
					drawValueAbove(graphics, i, liftPoint, "" + people[i]); // people in lift
					drawStringToSide(info[i], graphics); // direction / state text

					graphics.setColor(getStateColor(i));

					graphics.fillRect(liftPoint.x, liftPoint.y, liftDimension.width, liftDimension.height);

					graphics.setColor(Color.BLACK); // Draw frame for elevator
					graphics.drawRect(liftPoint.x, liftPoint.y, liftDimension.width, liftDimension.height);

					doMouseHighlight(graphics, getHeight(), floors[i]);

				}
			}
		});

		jframe.setVisible(true);

	}

	/**
	 * Paint the background with floor lines, level numbers and the base
	 * 
	 * @param graphics
	 * @param height
	 * @param width
	 */
	private void drawBackgroundGrid(Graphics graphics, int height, int width) {
		int i = 0;
		int numFloors = maxFloor - 1; // - minFloor;
		int levelHeight = (height - gHeight - leftOffset) / (maxFloor);
		int adjust = 0;
		StringBuilder levelLabelText = new StringBuilder();
		Color sky = new Color(135, 206, 235);

		if (minFloor > 0)
			adjust = 1;

		// Draw top
		graphics.setColor(sky);
		graphics.fillRect(0, 0, width, height - gHeight - levelHeight * (numFloors + 1));

		graphics.setColor(sky);
		graphics.fillRect(0, 0, leftOffset, height - gHeight);
		graphics.setColor(sky);
		graphics.fillRect(width - leftOffset, 0, width, height - gHeight);

		// Left line in grid
		graphics.setColor(Color.GRAY);
		graphics.drawLine(leftOffset, height - gHeight - levelHeight * maxFloor, leftOffset, jframe.getHeight());
		graphics.drawLine(width - leftOffset, height - gHeight - levelHeight * maxFloor, width - leftOffset,
				jframe.getHeight());

		levelLabelDimension.height = (int) fm.getStringBounds(levelLabelText.toString(), graphics).getHeight();

		gHeight = levelLabelDimension.height + 2 * LEFT_OFFSET;

		// Draw the floors, lines and level numbers and background
		for (i = 0; i < (numFloors + 1); i++) {
			levelLabelText.setLength(0); // clear it
			levelLabelText.append("L" + Integer.toString(i + minFloor));

			levelLabelDimension.width = (int) fm.getStringBounds(levelLabelText.toString(), graphics).getWidth();
			levelLabelDimension.height = (int) fm.getStringBounds(levelLabelText.toString(), graphics).getHeight();

			graphics.setColor(Color.BLACK); // Draw text
			graphics.drawString(levelLabelText.toString(), leftOffset - levelLabelDimension.width - 5,
					height - gHeight - levelHeight * i - levelHeight / 2 + levelLabelDimension.height / 2);

			graphics.setColor(Color.GRAY); // Draw floor lines
			graphics.drawLine(leftOffset, height - gHeight - levelHeight * i, width - leftOffset,
					height - gHeight - levelHeight * i);

		}

		// Draw last line
		graphics.setColor(Color.GRAY); // Draw last floor line
		graphics.drawLine(leftOffset, height - gHeight - levelHeight * i, width - leftOffset,
				height - gHeight - levelHeight * i);

		// Draw bottom part
		graphics.setColor(Color.DARK_GRAY);
		graphics.fillRect(0, height - gHeight, width, gHeight);

	}

	/**
	 * Optional method to get the lift colour from the elevator state;
	 * 
	 * @param the elevator number
	 * @return the colour to use
	 */
	private Color getStateColor(int i) {
		String message;
		Color color = Color.GRAY;

		if ((message = messages.getMessage(QueueType.OUTPUT, i + 1, 'S', true)) != null) {
			try {
				state[i] = Integer.parseInt(message);
			} catch (NumberFormatException ne) {
				LOGGER.warn("Invalid elevator state message received: {}", message);

			}
		}

		switch (state[i]) {
			case 0:
				color = Color.RED;
				break;
			case 1:
				color = Color.YELLOW;
				break;
			case 2:
				color = Color.LIGHT_GRAY;
				break;
			default:
				throw new IllegalArgumentException("Unexpected value: " + state[i]);
		}

		return color;
	}

	/**
	 * Optional method to display a string value to the right of the elevator in a
	 * box
	 * 
	 * @param liftLabelText
	 * @param graphics
	 */
	private void drawStringToSide(String liftLabelText, Graphics graphics) {

		if (liftLabelText != null && liftLabelText.length() > 0) // only do if we have have text
		{

			Dimension liftLabelTextDimension = new Dimension(
					(int) fm.getStringBounds(liftLabelText, graphics).getWidth(),
					(int) fm.getStringBounds(liftLabelText, graphics).getHeight());

			Dimension liftLabelDimension = new Dimension(liftLabelTextDimension.width + LABEL_OFFSET,
					liftLabelTextDimension.height + LEFT_OFFSET);

			if (liftLabelDimension.width < spacer) // make sure enough space to draw
			{

				graphics.setColor(new Color(244, 240, 232));
				graphics.fillRect(liftPoint.x + LEFT_OFFSET + liftDimension.width,
						liftPoint.y + liftDimension.height / 2 + LABEL_OFFSET - liftLabelDimension.height,
						liftLabelDimension.width, liftLabelDimension.height);

				graphics.setColor(Color.BLACK);
				graphics.drawRect(liftPoint.x + LEFT_OFFSET + liftDimension.width,
						liftPoint.y + liftDimension.height / 2 + LABEL_OFFSET - liftLabelDimension.height,
						liftLabelDimension.width, liftLabelDimension.height);

				graphics.drawString(liftLabelText,
						liftPoint.x + 10 + +liftDimension.width
								+ (liftLabelDimension.width - liftLabelTextDimension.width) / 2,
						liftPoint.y + liftDimension.height / 2 + liftLabelDimension.height / 2);

			}
		}

	}

	/**
	 * Option method to display a string value on the top of the elevator in a box
	 * 
	 * @param graphics
	 * @param value
	 * @param liftPoint
	 */
	private void drawValueAbove(Graphics graphics, int liftNo, Point liftPoint, String text) {
		// Get passenger number and display it above elevator
		Dimension liftLabelTextDimension = new Dimension(
				(int) fm.getStringBounds(text, graphics).getWidth(),
				(int) fm.getStringBounds(text, graphics).getHeight());

		Dimension liftLabelDimension = new Dimension(liftLabelTextDimension.width,
				liftLabelTextDimension.height + LEFT_OFFSET);

		if (liftLabelDimension.width <= liftWidth) // check it fits
		{
			graphics.setColor(new Color(244, 240, 232));
			graphics.fillRect(liftPoint.x, liftPoint.y - liftLabelDimension.height, liftDimension.width,
					liftLabelDimension.height);

			graphics.setColor(Color.BLACK);
			graphics.drawRect(liftPoint.x, liftPoint.y - liftLabelDimension.height, liftDimension.width,
					liftLabelDimension.height);
			graphics.drawString(text,
					liftPoint.x + liftDimension.width / 2 - liftLabelTextDimension.width / 2,
					liftPoint.y - (liftLabelDimension.height + (LEFT_OFFSET / 2)) / 2
							+ liftLabelTextDimension.height / 2);
		}

	}

	/**
	 * Optional method to display another string value to the right of the elevator
	 * in a box above the string drawn in the drawStringToSide method.
	 * 
	 * @param liftLabelText
	 * @param graphics
	 */
	private void drawValueToSide(String liftLabelText, Graphics graphics) {
		if (liftLabelText != null && liftLabelText.length() > 0) {
			Dimension liftLabelTextDimension = new Dimension(
					(int) fm.getStringBounds(liftLabelText, graphics).getWidth(),
					(int) fm.getStringBounds(liftLabelText, graphics).getHeight());

			Dimension liftLabelDimension = new Dimension(liftLabelTextDimension.width + LABEL_OFFSET,
					liftLabelTextDimension.height + LEFT_OFFSET);

			if (liftLabelDimension.width < spacer) // room for label to be drawn
			{
				graphics.setColor(new Color(244, 240, 232));
				graphics.fillRect(liftPoint.x + LEFT_OFFSET + liftDimension.width,
						liftPoint.y + liftDimension.height / 2 - LEFT_OFFSET - liftLabelDimension.height,
						liftLabelDimension.width, liftLabelDimension.height);

				graphics.setColor(Color.BLACK);
				graphics.drawRect(liftPoint.x + LEFT_OFFSET + liftDimension.width,
						liftPoint.y + liftDimension.height / 2 - LEFT_OFFSET - liftLabelDimension.height,
						liftLabelDimension.width, liftLabelDimension.height);

				graphics.drawString(liftLabelText,
						liftPoint.x + liftDimension.width + LEFT_OFFSET + liftLabelDimension.width / 2
								- liftLabelTextDimension.width / 2,
						liftPoint.y + liftDimension.height / 2 - LEFT_OFFSET - liftLabelTextDimension.height / 2);
			}
		}

	}

	/**
	 * Optional method to display a box containing the elevator number when the
	 * mouse is held over the elevator.
	 * 
	 * @param graphics
	 * @param height
	 */
	private void doMouseHighlight(Graphics graphics, int height, int currentFloor) {
		int levelHeight = (height / (maxFloor - minFloor));
		int adjustment = 0;// -minFloor;
		StringBuilder liftLabelText = new StringBuilder();
		Dimension mliftLabelTextDimension = new Dimension();
		Dimension mliftLabelDimension = new Dimension();
		Point mLiftPoint = new Point();
		Point mousePoint = MouseInfo.getPointerInfo().getLocation();
		SwingUtilities.convertPointFromScreen(mousePoint, jframe);

		// HOVER OVER ELEVATOR LABEL (IN SERIES SO THERE IS PROCEEDING ELEVATORS DON'T
		// OVERLAP WITH THE LABEL)
		for (int i = 0; i < numLift; i++) {
			mLiftPoint.x = leftOffset + spacer + i * (spacer + liftDimension.width);
			mLiftPoint.y = (height - liftDimension.height - gHeight)
					- (currentFloor + adjustment) * levelHeight;

			// COLLISION DETECTION
			if (mousePoint.x > mLiftPoint.x && mousePoint.x < mLiftPoint.x + liftDimension.width
					&& mousePoint.y > mLiftPoint.y && mousePoint.y < mLiftPoint.y + liftDimension.height) {

				liftLabelText.setLength(0);
				liftLabelText.append("E" + Integer.toString(i + 1));

				mliftLabelTextDimension.width = (int) fm.getStringBounds(liftLabelText.toString(), graphics).getWidth();
				mliftLabelTextDimension.height = (int) fm.getStringBounds(liftLabelText.toString(), graphics)
						.getHeight();

				mliftLabelDimension.width = mliftLabelTextDimension.width + 30;
				mliftLabelDimension.height = mliftLabelTextDimension.height + LABEL_OFFSET;

				graphics.setColor(new Color(244, 240, 232));

				graphics.fillRect(mousePoint.x, mousePoint.y - mliftLabelDimension.height, mliftLabelDimension.width,
						mliftLabelDimension.height);

				graphics.setColor(Color.RED);
				graphics.drawRect(mousePoint.x, mousePoint.y - mliftLabelDimension.height, mliftLabelDimension.width,
						mliftLabelDimension.height);

				graphics.setColor(Color.BLACK);
				graphics.drawString(liftLabelText.toString(),
						mousePoint.x + mliftLabelDimension.width / 2 - mliftLabelTextDimension.width / 2,
						mousePoint.y - mliftLabelDimension.height / 2 + mliftLabelTextDimension.height / 2);
			}
		}
	}

	/**
	 * Stop the timer and close Graphics
	 */
	/**
	 * Closes the frame and stops repaint updates.
	 */
	public void close() {
		if (SwingUtilities.isEventDispatchThread()) {
			closeOnEdt();
			return;
		}
		SwingUtilities.invokeLater(this::closeOnEdt);
	}

	private void closeOnEdt() {
		timer.stop();
		if (jframe != null) {
			jframe.setVisible(false);
			jframe.dispose();
			jframe = null;
		}
	}

}
